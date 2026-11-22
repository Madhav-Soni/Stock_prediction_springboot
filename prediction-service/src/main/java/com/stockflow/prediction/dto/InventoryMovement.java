package com.stockflow.prediction.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record InventoryMovement(
        Long id,
        String type,
        int quantity,
        int quantityAfter,
        Instant createdAt
) {}
