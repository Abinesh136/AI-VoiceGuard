package com.voiceguard.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.voiceguard.entity.RcaReport;
import com.voiceguard.enums.RcaStatus;

/**
 * Spring Data JPA repository for the rca_reports table.
 */
@Repository
public interface RcaReportRepository extends JpaRepository<RcaReport, Long> {

    Optional<RcaReport> findByReportId(String reportId);

    List<RcaReport> findByCallRecordCallIdOrderByInvestigationTimestampDesc(String callId);

    Page<RcaReport> findByResolutionStatus(RcaStatus resolutionStatus, Pageable pageable);

    @Query("""
            SELECT r FROM RcaReport r
            WHERE (:status IS NULL OR r.resolutionStatus = :status)
              AND (:search IS NULL
                   OR LOWER(r.reportId) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(r.callRecord.callId) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(r.suspectedRootCause) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<RcaReport> searchReports(
            @Param("status") RcaStatus status,
            @Param("search") String search,
            Pageable pageable);
}
