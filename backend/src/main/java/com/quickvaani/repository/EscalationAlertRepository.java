package com.quickvaani.repository;

import com.quickvaani.model.EscalationAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EscalationAlertRepository extends JpaRepository<EscalationAlert, Long> {
    List<EscalationAlert> findAllByOrderByCreatedAtDesc();
    List<EscalationAlert> findByHandoffStatusOrderByCreatedAtDesc(String handoffStatus);
}
