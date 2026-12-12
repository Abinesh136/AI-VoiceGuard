package com.voiceguard.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.voiceguard.entity.CallEvent;
import com.voiceguard.enums.ComponentType;
import com.voiceguard.enums.EventStatus;

/**
 * Spring Data JPA repository for the call_events table.
 */
@Repository
public interface CallEventRepository extends JpaRepository<CallEvent, Long> {

    Optional<CallEvent> findByEventId(String eventId);

    boolean existsByEventId(String eventId);

    List<CallEvent> findByCallRecordCallIdOrderByEventTimestampAsc(String callId);

    List<CallEvent> findByComponentAndEventStatus(ComponentType component, EventStatus eventStatus);
}
