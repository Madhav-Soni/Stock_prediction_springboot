package com.stockflow.prediction.repository;

import com.stockflow.prediction.entity.ForecastResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ForecastResultRepository extends JpaRepository<ForecastResult, Long> {

    /** All forecast runs for a specific product, newest first. */
    Page<ForecastResult> findByProductIdOrderByGeneratedAtDesc(Long productId, Pageable pageable);

    /** All forecast runs by a specific user, newest first. */
    Page<ForecastResult> findByRequestedByOrderByGeneratedAtDesc(String requestedBy, Pageable pageable);
}
