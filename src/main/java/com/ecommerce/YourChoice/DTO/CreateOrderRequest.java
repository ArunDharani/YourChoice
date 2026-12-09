package com.ecommerce.YourChoice.DTO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateOrderRequest(
        @NotEmpty List<@Valid OrderLineRequest> items,
        @NotBlank @Size(max = 500) String shippingAddress,
        @Pattern(regexp = "COD") String paymentMethod) {
}