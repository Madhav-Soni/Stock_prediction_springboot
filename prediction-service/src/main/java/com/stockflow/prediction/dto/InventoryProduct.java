package com.stockflow.prediction.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

/** The part of the inventory service's product response that forecasting needs. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record InventoryProduct(
        Long id,
        String sku,
        String name,
        int quantityOnHand,
        int reorderLevel,
        Instant createdAt
) {}
