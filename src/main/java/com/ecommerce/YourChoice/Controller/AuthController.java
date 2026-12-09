package com.ecommerce.YourChoice.Controller;

import com.ecommerce.YourChoice.DTO.AuthResponse;
import com.ecommerce.YourChoice.DTO.AuthStartResponse;
import com.ecommerce.YourChoice.DTO.LoginRequest;
import com.ecommerce.YourChoice.DTO.RegisterRequest;
import com.ecommerce.YourChoice.DTO.VerifyLoginRequest;
import com.ecommerce.YourChoice.ServiceImp.AuthenticationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthenticationService authenticationService;
    private final boolean exposeVerificationCode;

    public AuthController(
            AuthenticationService authenticationService,
            @Value("${app.auth.expose-verification-code:false}") boolean exposeVerificationCode) {
        this.authenticationService = authenticationService;
        this.exposeVerificationCode = exposeVerificationCode;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthStartResponse> register(@Valid @RequestBody RegisterRequest request) {
        authenticationService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new AuthStartResponse("Account created. Sign in to receive a verification code.", null));
    }

    @PostMapping("/login")
    public AuthStartResponse login(@Valid @RequestBody LoginRequest request) {
        String code = authenticationService.startLogin(request);
        return new AuthStartResponse("Verification code sent. It expires in 5 minutes.",
                exposeVerificationCode ? code : null);
    }

    @PostMapping("/verify")
    public AuthResponse verify(@Valid @RequestBody VerifyLoginRequest request) {
        return authenticationService.verifyLogin(request);
    }
}