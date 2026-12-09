package com.ecommerce.YourChoice.DTO;

public record AuthResponse(String accessToken, String tokenType, long expiresIn, CustomerProfileDTO customer) {
}