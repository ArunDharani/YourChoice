package com.ecommerce.YourChoice.Repository;

import com.ecommerce.YourChoice.Entity.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, Long> {
    List<CustomerOrder> findByCustomer_EmailOrderByCreatedAtDesc(String email);
}