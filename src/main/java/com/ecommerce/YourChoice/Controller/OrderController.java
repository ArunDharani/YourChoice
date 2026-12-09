package com.ecommerce.YourChoice.Controller;

import com.ecommerce.YourChoice.DTO.CreateOrderRequest;
import com.ecommerce.YourChoice.DTO.OrderResponse;
import com.ecommerce.YourChoice.ServiceImp.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(Principal principal, @Valid @RequestBody CreateOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.placeOrder(principal.getName(), request));
    }

    @GetMapping
    public List<OrderResponse> myOrders(Principal principal) {
        return orderService.getOrdersFor(principal.getName());
    }
}