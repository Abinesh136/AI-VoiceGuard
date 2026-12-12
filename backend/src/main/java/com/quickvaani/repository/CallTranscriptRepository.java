package com.quickvaani.repository;

import com.quickvaani.model.CallTranscript;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CallTranscriptRepository extends JpaRepository<CallTranscript, Long> {
    List<CallTranscript> findByCallSessionIdOrderByCreatedAtAsc(Long callSessionId);
}
