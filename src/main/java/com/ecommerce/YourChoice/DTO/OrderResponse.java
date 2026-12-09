package com.ecommerce.YourChoice.DTO;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(Long orderId, String status, String shippingAddress, BigDecimal total,
                            Instant createdAt, List<OrderLineResponse> items) {
}