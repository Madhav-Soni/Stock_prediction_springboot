package com.stockflow.prediction.messaging;

import java.time.Instant;

/**
 * Mirrors the event published by the inventory service.
 * Must match the field names in inventory-service LowStockEvent.
 */
public record LowStockEvent(
        Long    productId,
        String  sku,
        String  productName,
        int     quantityOnHand,
        int     reorderLevel,
        String  triggeredBy,
        Instant occurredAt
) {}
