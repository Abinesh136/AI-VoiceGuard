package com.quickvaani.repository;

import com.quickvaani.model.CallSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CallSessionRepository extends JpaRepository<CallSession, Long> {
    List<CallSession> findAllByOrderByStartedAtDesc();
    List<CallSession> findByOrderIdOrderByStartedAtDesc(Long orderId);
    Optional<CallSession> findBySessionCode(String sessionCode);
    List<CallSession> findByStatusIn(List<String> statuses);
}
