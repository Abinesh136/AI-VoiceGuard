package com.voiceguard.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.voiceguard.entity.FailureRecord;
import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.FailureCategory;
import com.voiceguard.enums.RcaStatus;

/**
 * Spring Data JPA repository for the failures table.
 */
@Repository
public interface FailureRecordRepository extends JpaRepository<FailureRecord, Long> {

    Optional<FailureRecord> findByFailureId(String failureId);

    List<FailureRecord> findByCallRecordCallIdOrderByDetectionTimestampAsc(String callId);

    Page<FailureRecord> findByComponent(ComponentType component, Pageable pageable);

    Page<FailureRecord> findByFailureCategory(FailureCategory failureCategory, Pageable pageable);

    Page<FailureRecord> findByInvestigationStatus(RcaStatus status, Pageable pageable);
}
