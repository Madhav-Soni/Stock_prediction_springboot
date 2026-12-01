package com.stockflow.prediction.dto;

import java.time.Instant;

public record ForecastResponse(
        Long productId,
        String sku,
        String name,
        int quantityOnHand,
        int reorderLevel,
        int analysisWindowDays,
        int totalDemandInWindow,
        double averageDailyDemand,
        double recentAverageDailyDemand,
        String trend,
        int forecastHorizonDays,
        int forecastDemand,
        Double daysUntilStockout,
        int leadTimeDays,
        int safetyStock,
        int reorderPoint,
        boolean needsReorder,
        int suggestedReorderQuantity,
        String stockoutRisk,
        Instant generatedAt,
        // Resilience: true when Inventory Service was unreachable and a cached result was returned.
        boolean fromCachedResult,
        String cacheNote
) {}
