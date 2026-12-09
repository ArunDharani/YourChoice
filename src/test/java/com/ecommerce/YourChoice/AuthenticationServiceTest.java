package com.ecommerce.YourChoice;

import com.ecommerce.YourChoice.DTO.LoginRequest;
import com.ecommerce.YourChoice.DTO.RegisterRequest;
import com.ecommerce.YourChoice.DTO.VerifyLoginRequest;
import com.ecommerce.YourChoice.Entity.Customer;
import com.ecommerce.YourChoice.Exception.APIException;
import com.ecommerce.YourChoice.Repository.CustomerRepository;
import com.ecommerce.YourChoice.ServiceImp.AuthenticationService;
import com.ecommerce.YourChoice.ServiceImp.JwtService;
import com.ecommerce.YourChoice.ServiceImp.OtpDeliveryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthenticationServiceTest {
    private CustomerRepository customers;
    private BCryptPasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private OtpDeliveryService otpDelivery;
    private AuthenticationService service;

    @BeforeEach
    void setUp() {
        customers = mock(CustomerRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        jwtService = mock(JwtService.class);
        otpDelivery = mock(OtpDeliveryService.class);
        service = new AuthenticationService(customers, passwordEncoder, jwtService, otpDelivery);
    }

    @Test
    void registersNormalizedEmailWithHashedPassword() {
        when(customers.existsByEmailIgnoreCase("taylor@example.test")).thenReturn(false);

        service.register(new RegisterRequest("Taylor Shopper", "Taylor@Example.Test", "correct-horse-42"));

        ArgumentCaptor<Customer> account = ArgumentCaptor.forClass(Customer.class);
        verify(customers).save(account.capture());
        assertEquals("taylor@example.test", account.getValue().getEmail());
        assertTrue(passwordEncoder.matches("correct-horse-42", account.getValue().getPasswordHash()));
        assertEquals("USER", account.getValue().getRole());
    }

    @Test
    void passwordAndOneTimeCodeAreRequiredBeforeJwtIsIssued() {
        Customer customer = new Customer();
        customer.setId(8L);
        customer.setFullName("Taylor Shopper");
        customer.setEmail("taylor@example.test");
        customer.setPasswordHash(passwordEncoder.encode("correct-horse-42"));
        customer.setRole("USER");
        when(customers.findByEmailIgnoreCase("taylor@example.test")).thenReturn(Optional.of(customer));
        when(customers.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtService.issueToken(customer)).thenReturn("signed-token");
        when(jwtService.getExpirationSeconds()).thenReturn(3600L);

        service.startLogin(new LoginRequest("Taylor@Example.Test", "correct-horse-42"));
        ArgumentCaptor<String> deliveredCode = ArgumentCaptor.forClass(String.class);
        verify(otpDelivery).deliver(org.mockito.ArgumentMatchers.eq("taylor@example.test"), deliveredCode.capture());
        var response = service.verifyLogin(new VerifyLoginRequest("taylor@example.test", deliveredCode.getValue()));

        assertEquals("signed-token", response.accessToken());
        assertEquals("Taylor Shopper", response.customer().fullName());
        assertEquals(null, customer.getVerificationCodeHash());
    }

    @Test
    void rejectsInvalidPasswordAndVerificationCode() {
        Customer customer = new Customer();
        customer.setEmail("taylor@example.test");
        customer.setPasswordHash(passwordEncoder.encode("correct-horse-42"));
        when(customers.findByEmailIgnoreCase("taylor@example.test")).thenReturn(Optional.of(customer));

        assertThrows(APIException.class,
                () -> service.startLogin(new LoginRequest("taylor@example.test", "wrong-password")));
        assertThrows(APIException.class,
                () -> service.verifyLogin(new VerifyLoginRequest("taylor@example.test", "000000")));
    }
}