package com.quickvaani.repository;

import com.quickvaani.model.CodCollection;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CodCollectionRepository extends JpaRepository<CodCollection, Long> {
    List<CodCollection> findAllByOrderByUpdatedAtDesc();
    Optional<CodCollection> findByOrderId(Long orderId);
}
