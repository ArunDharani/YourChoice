package com.ecommerce.YourChoice.ServiceImp;

import com.ecommerce.YourChoice.DTO.AuthResponse;
import com.ecommerce.YourChoice.DTO.CustomerProfileDTO;
import com.ecommerce.YourChoice.DTO.LoginRequest;
import com.ecommerce.YourChoice.DTO.RegisterRequest;
import com.ecommerce.YourChoice.DTO.VerifyLoginRequest;
import com.ecommerce.YourChoice.Entity.Customer;
import com.ecommerce.YourChoice.Exception.APIException;
import com.ecommerce.YourChoice.Repository.CustomerRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

@Service
public class AuthenticationService {
    private final CustomerRepository customers;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final OtpDeliveryService otpDeliveryService;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthenticationService(CustomerRepository customers, PasswordEncoder passwordEncoder, JwtService jwtService,
                                 OtpDeliveryService otpDeliveryService) {
        this.customers = customers;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.otpDeliveryService = otpDeliveryService;
    }

    @Transactional
    public void register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (customers.existsByEmailIgnoreCase(email)) {
            throw new APIException("An account with this email already exists");
        }
        Customer customer = new Customer();
        customer.setFullName(request.fullName().trim());
        customer.setEmail(email);
        customer.setPasswordHash(passwordEncoder.encode(request.password()));
        customer.setRole("USER");
        customers.save(customer);
    }

    @Transactional
    public String startLogin(LoginRequest request) {
        Customer customer = customers.findByEmailIgnoreCase(normalizeEmail(request.email()))
                .filter(account -> passwordEncoder.matches(request.password(), account.getPasswordHash()))
                .orElseThrow(() -> new APIException("Invalid email or password"));

        String code = String.format(Locale.ROOT, "%06d", secureRandom.nextInt(1_000_000));
        customer.setVerificationCodeHash(passwordEncoder.encode(code));
        customer.setVerificationCodeExpiresAt(Instant.now().plus(5, ChronoUnit.MINUTES));
        customers.save(customer);
        otpDeliveryService.deliver(customer.getEmail(), code);
        return code;
    }

    @Transactional
    public AuthResponse verifyLogin(VerifyLoginRequest request) {
        Customer customer = customers.findByEmailIgnoreCase(normalizeEmail(request.email()))
                .orElseThrow(() -> new APIException("Invalid or expired verification code"));
        boolean expired = customer.getVerificationCodeExpiresAt() == null
                || customer.getVerificationCodeExpiresAt().isBefore(Instant.now());
        if (expired || customer.getVerificationCodeHash() == null
                || !passwordEncoder.matches(request.code(), customer.getVerificationCodeHash())) {
            throw new APIException("Invalid or expired verification code");
        }

        customer.setVerificationCodeHash(null);
        customer.setVerificationCodeExpiresAt(null);
        customers.save(customer);
        CustomerProfileDTO profile = new CustomerProfileDTO(
                customer.getId(), customer.getFullName(), customer.getEmail(), customer.getRole());
        return new AuthResponse(jwtService.issueToken(customer), "Bearer", jwtService.getExpirationSeconds(), profile);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}