package com.ecommerce.YourChoice.DTO;

import java.math.BigDecimal;

public record OrderLineResponse(Long productId, String productName, Integer quantity, BigDecimal unitPrice) {
}