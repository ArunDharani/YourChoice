package com.ecommerce.YourChoice;

import com.ecommerce.YourChoice.Entity.Customer;
import com.ecommerce.YourChoice.ServiceImp.JwtService;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {
    private final JwtService jwtService = new JwtService("test-signing-key-with-at-least-thirty-two-bytes", 30);

    @Test
    void issuesTokenWithCustomerIdentityAndRole() {
        Customer customer = new Customer();
        customer.setEmail("shopper@example.test");
        customer.setRole("USER");

        var claims = jwtService.parse(jwtService.issueToken(customer));

        assertEquals("shopper@example.test", claims.getSubject());
        assertEquals("USER", claims.get("role", String.class));
        assertEquals(1800, jwtService.getExpirationSeconds());
    }

    @Test
    void rejectsTamperedToken() {
        Customer customer = new Customer();
        customer.setEmail("shopper@example.test");
        customer.setRole("USER");
        String token = jwtService.issueToken(customer);

        assertThrows(JwtException.class, () -> jwtService.parse(token + "tampered"));
    }
}