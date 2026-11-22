package com.stockflow.inventory.dto;

import java.time.Instant;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        String description,
        String unit,
        int reorderLevel,
        int quantityOnHand,
        boolean lowStock,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {}
