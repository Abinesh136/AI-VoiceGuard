package com.voiceguard.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.voiceguard.entity.InvestigationNote;

/**
 * Spring Data JPA repository for the investigation_notes table.
 */
@Repository
public interface InvestigationNoteRepository extends JpaRepository<InvestigationNote, Long> {

    List<InvestigationNote> findByRcaReportReportIdOrderByCreatedAtAsc(String reportId);
}
