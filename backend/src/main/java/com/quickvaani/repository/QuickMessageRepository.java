package com.quickvaani.repository;

import com.quickvaani.model.QuickMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface QuickMessageRepository extends JpaRepository<QuickMessage, Long> {
    List<QuickMessage> findByOrderIdOrderByCreatedAtDesc(Long orderId);
}
