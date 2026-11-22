package com.stockflow.inventory.dto;

import com.stockflow.inventory.entity.MovementType;

import java.time.Instant;

public record MovementResponse(
        Long id,
        Long productId,
        MovementType type,
        int quantity,
        int quantityAfter,
        String reason,
        String performedBy,
        Instant createdAt
) {}
