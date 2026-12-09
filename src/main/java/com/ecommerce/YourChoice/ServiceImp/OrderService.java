package com.ecommerce.YourChoice.ServiceImp;

import com.ecommerce.YourChoice.DTO.CreateOrderRequest;
import com.ecommerce.YourChoice.DTO.OrderLineResponse;
import com.ecommerce.YourChoice.DTO.OrderResponse;
import com.ecommerce.YourChoice.Entity.Customer;
import com.ecommerce.YourChoice.Entity.CustomerOrder;
import com.ecommerce.YourChoice.Entity.OrderItem;
import com.ecommerce.YourChoice.Entity.Product;
import com.ecommerce.YourChoice.Exception.APIException;
import com.ecommerce.YourChoice.Exception.ResourceNotFoundException;
import com.ecommerce.YourChoice.Repository.CustomerOrderRepository;
import com.ecommerce.YourChoice.Repository.CustomerRepository;
import com.ecommerce.YourChoice.Repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class OrderService {
    private final CustomerRepository customers;
    private final CustomerOrderRepository orders;
    private final ProductRepository products;

    public OrderService(CustomerRepository customers, CustomerOrderRepository orders, ProductRepository products) {
        this.customers = customers;
        this.orders = orders;
        this.products = products;
    }

    @Transactional
    public OrderResponse placeOrder(String email, CreateOrderRequest request) {
        Customer customer = customers.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("customer", "email", email));
        CustomerOrder order = new CustomerOrder();
        order.setCustomer(customer);
        order.setShippingAddress(request.shippingAddress().trim());
        order.setStatus("PLACED");

        BigDecimal total = BigDecimal.ZERO;
        for (var requestedItem : request.items()) {
            Product product = products.findById(requestedItem.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("product", "id", requestedItem.productId()));
            int available = product.getQuantity() == null ? 0 : product.getQuantity();
            if (available < requestedItem.quantity()) {
                throw new APIException("Not enough stock for " + product.getProductName());
            }
            double effectivePrice = product.getSpecialPrice() != null
                    ? product.getSpecialPrice()
                    : product.getPrice();
            BigDecimal unitPrice = BigDecimal.valueOf(effectivePrice).setScale(2, java.math.RoundingMode.HALF_UP);
            product.setQuantity(available - requestedItem.quantity());
            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProductId(product.getProductId());
            item.setProductName(product.getProductName());
            item.setQuantity(requestedItem.quantity());
            item.setUnitPrice(unitPrice);
            order.getItems().add(item);
            total = total.add(unitPrice.multiply(BigDecimal.valueOf(requestedItem.quantity())));
        }
        order.setTotal(total);
        return toResponse(orders.save(order));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersFor(String email) {
        return orders.findByCustomer_EmailOrderByCreatedAtDesc(email).stream().map(this::toResponse).toList();
    }

    private OrderResponse toResponse(CustomerOrder order) {
        List<OrderLineResponse> items = order.getItems().stream()
                .map(item -> new OrderLineResponse(item.getProductId(), item.getProductName(),
                        item.getQuantity(), item.getUnitPrice()))
                .toList();
        return new OrderResponse(order.getId(), order.getStatus(), order.getShippingAddress(),
                order.getTotal(), order.getCreatedAt(), items);
    }
}