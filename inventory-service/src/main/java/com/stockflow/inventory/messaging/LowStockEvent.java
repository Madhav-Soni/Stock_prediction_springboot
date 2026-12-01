package com.stockflow.inventory.messaging;

import java.time.Instant;

/**
 * Async event published to RabbitMQ when a stock-OUT movement leaves
 * a product at or below its reorder level.
 */
public record LowStockEvent(
        Long   productId,
        String sku,
        String productName,
        int    quantityOnHand,
        int    reorderLevel,
        String triggeredBy,   // username who recorded the movement
        Instant occurredAt
) {}
