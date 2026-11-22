package com.stockflow.inventory.repository;

import com.stockflow.inventory.entity.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    Page<StockMovement> findByProductIdAndCreatedAtBetweenOrderByCreatedAtDesc(
            Long productId, Instant from, Instant to, Pageable pageable);
}
