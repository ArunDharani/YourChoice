package com.ecommerce.YourChoice;

import com.ecommerce.YourChoice.DTO.CreateOrderRequest;
import com.ecommerce.YourChoice.DTO.OrderLineRequest;
import com.ecommerce.YourChoice.Entity.Customer;
import com.ecommerce.YourChoice.Entity.CustomerOrder;
import com.ecommerce.YourChoice.Entity.Product;
import com.ecommerce.YourChoice.Exception.APIException;
import com.ecommerce.YourChoice.Repository.CustomerOrderRepository;
import com.ecommerce.YourChoice.Repository.CustomerRepository;
import com.ecommerce.YourChoice.Repository.ProductRepository;
import com.ecommerce.YourChoice.ServiceImp.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderServiceTest {
    private CustomerRepository customers;
    private CustomerOrderRepository orders;
    private ProductRepository products;
    private OrderService service;
    private Product product;

    @BeforeEach
    void setUp() {
        customers = mock(CustomerRepository.class);
        orders = mock(CustomerOrderRepository.class);
        products = mock(ProductRepository.class);
        service = new OrderService(customers, orders, products);
        Customer customer = new Customer();
        customer.setEmail("taylor@example.test");
        when(customers.findByEmailIgnoreCase("taylor@example.test")).thenReturn(Optional.of(customer));
        product = new Product();
        product.setProductId(42L);
        product.setProductName("Everyday tote");
        product.setPrice(100.0);
        product.setSpecialPrice(85.0);
        product.setQuantity(5);
        when(products.findById(42L)).thenReturn(Optional.of(product));
        when(orders.save(any(CustomerOrder.class))).thenAnswer(invocation -> {
            CustomerOrder order = invocation.getArgument(0);
            order.setId(900L);
            order.setCreatedAt(Instant.now());
            return order;
        });
    }

    @Test
    void placesOrderAtCurrentSalePriceAndReservesStock() {
        var response = service.placeOrder("taylor@example.test", request(2));

        assertEquals(900L, response.orderId());
        assertEquals("PLACED", response.status());
        assertEquals("170.00", response.total().toPlainString());
        assertEquals(3, product.getQuantity());
        assertEquals(2, response.items().getFirst().quantity());
    }

    @Test
    void rejectsOrderWhenInventoryIsInsufficient() {
        assertThrows(APIException.class, () -> service.placeOrder("taylor@example.test", request(6)));
        verify(orders, never()).save(any(CustomerOrder.class));
        assertEquals(5, product.getQuantity());
    }

    private CreateOrderRequest request(int quantity) {
        return new CreateOrderRequest(List.of(new OrderLineRequest(42L, quantity)), "12 Garden Street", "COD");
    }
}