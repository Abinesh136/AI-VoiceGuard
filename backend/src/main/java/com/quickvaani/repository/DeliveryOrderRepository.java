package com.quickvaani.repository;

import com.quickvaani.model.DeliveryOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DeliveryOrderRepository extends JpaRepository<DeliveryOrder, Long> {
    List<DeliveryOrder> findAllByOrderByCreatedAtDesc();
    Optional<DeliveryOrder> findByOrderCode(String orderCode);
    List<DeliveryOrder> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<DeliveryOrder> findByPartnerIdOrderByCreatedAtDesc(Long partnerId);
}
