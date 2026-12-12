package com.voiceguard.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.voiceguard.entity.CallRecord;
import com.voiceguard.enums.CallStatus;

/**
 * Spring Data JPA repository for the calls table.
 */
@Repository
public interface CallRecordRepository extends JpaRepository<CallRecord, Long> {

    Optional<CallRecord> findByCallId(String callId);

    boolean existsByCallId(String callId);

    Page<CallRecord> findByCallStatus(CallStatus callStatus, Pageable pageable);

    List<CallRecord> findByCallStatusOrderByCallStartTimeDesc(CallStatus callStatus);

    Page<CallRecord> findByAgentId(String agentId, Pageable pageable);

    Page<CallRecord> findByCallStartTimeBetween(LocalDateTime start, LocalDateTime end, Pageable pageable);

    @Query("""
            SELECT c FROM CallRecord c
            WHERE (:status IS NULL OR c.callStatus = :status)
              AND (:agentId IS NULL OR c.agentId = :agentId)
              AND (:language IS NULL OR c.language = :language)
              AND (:startTime IS NULL OR c.callStartTime >= :startTime)
              AND (:endTime IS NULL OR c.callStartTime <= :endTime)
              AND (:search IS NULL OR LOWER(c.callId) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<CallRecord> searchCalls(
            @Param("status") CallStatus status,
            @Param("agentId") String agentId,
            @Param("language") String language,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("search") String search,
            Pageable pageable);
}
