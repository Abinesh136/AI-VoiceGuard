package com.voiceguard.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.voiceguard.entity.WebhookLog;
import com.voiceguard.enums.WebhookDeliveryStatus;

/**
 * Spring Data JPA repository for the webhook_logs table.
 */
@Repository
public interface WebhookLogRepository extends JpaRepository<WebhookLog, Long> {

    Optional<WebhookLog> findByWebhookId(String webhookId);

    boolean existsByWebhookId(String webhookId);

    List<WebhookLog> findByCallRecordCallIdOrderByRequestTimestampAsc(String callId);

    Page<WebhookLog> findByDeliveryStatusIn(Collection<WebhookDeliveryStatus> statuses, Pageable pageable);

    List<WebhookLog> findByHttpStatusCode(Integer httpStatusCode);
}
