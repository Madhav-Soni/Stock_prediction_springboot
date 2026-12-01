package com.stockflow.prediction.service;

import com.stockflow.prediction.dto.ForecastResponse;
import com.stockflow.prediction.dto.InventoryMovement;
import com.stockflow.prediction.dto.InventoryProduct;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Pure forecasting maths (no I/O).
 *
 * Demand = stock issued (OUT movements) per UTC calendar day. The average daily demand is a simple
 * moving average over the analysis window, counting days with no sales as zero. For products younger
 * than the window, only the days since the product was created are used.
 */
@Service
public class DemandForecastService {
    /** z-score for a 95% service level. */
    private static final double SERVICE_LEVEL_Z = 1.65;

    public ForecastResponse forecast(InventoryProduct product,
                                     List<InventoryMovement> movements,
                                     int days,
                                     int horizonDays,
                                     int leadTimeDays,
                                     Instant now) {
        LocalDate today = now.atZone(ZoneOffset.UTC).toLocalDate();
        LocalDate createdDate = product.createdAt() == null
                ? today
                : product.createdAt().atZone(ZoneOffset.UTC).toLocalDate();
        long productAgeDays = ChronoUnit.DAYS.between(createdDate, today) + 1;
        int window = (int) Math.max(1, Math.min(days, productAgeDays));
        LocalDate start = today.minusDays(window - 1L);

        double[] daily = new double[window];
        for (InventoryMovement movement : movements) {
            if (!"OUT".equals(movement.type()) || movement.createdAt() == null) {
                continue;
            }
            LocalDate day = movement.createdAt().atZone(ZoneOffset.UTC).toLocalDate();
            if (day.isBefore(start) || day.isAfter(today)) {
                continue;
            }
            daily[(int) ChronoUnit.DAYS.between(start, day)] += movement.quantity();
        }

        double total = 0;
        for (double value : daily) {
            total += value;
        }
        double mean = total / window;

        double squaredDifferences = 0;
        for (double value : daily) {
            squaredDifferences += (value - mean) * (value - mean);
        }
        double standardDeviation = Math.sqrt(squaredDifferences / window);

        int recentDays = Math.min(7, window);
        double recentTotal = 0;
        for (int i = window - recentDays; i < window; i++) {
            recentTotal += daily[i];
        }
        double recentMean = recentTotal / recentDays;

        String trend;
        if (total == 0) {
            trend = "NO_DEMAND";
        } else if (window < 14) {
            trend = "INSUFFICIENT_DATA";
        } else if (recentMean > mean * 1.2) {
            trend = "INCREASING";
        } else if (recentMean < mean * 0.8) {
            trend = "DECREASING";
        } else {
            trend = "STABLE";
        }

        int onHand = product.quantityOnHand();
        int forecastDemand = (int) Math.ceil(mean * horizonDays);
        Double daysUntilStockout = mean > 0 ? round1(onHand / mean) : null;
        int safetyStock = (int) Math.ceil(SERVICE_LEVEL_Z * standardDeviation * Math.sqrt(leadTimeDays));
        int reorderPoint = (int) Math.ceil(mean * leadTimeDays) + safetyStock;
        int suggested = (int) Math.max(0, Math.ceil(mean * (leadTimeDays + horizonDays) + safetyStock - onHand));
        boolean needsReorder = mean > 0 && onHand <= reorderPoint;

        String risk;
        if (daysUntilStockout == null) {
            risk = "NONE";
        } else if (daysUntilStockout < leadTimeDays) {
            risk = "HIGH";
        } else if (daysUntilStockout < leadTimeDays + horizonDays) {
            risk = "MEDIUM";
        } else {
            risk = "LOW";
        }

        return new ForecastResponse(
                product.id(),
                product.sku(),
                product.name(),
                onHand,
                product.reorderLevel(),
                window,
                (int) Math.round(total),
                round2(mean),
                round2(recentMean),
                trend,
                horizonDays,
                forecastDemand,
                daysUntilStockout,
                leadTimeDays,
                safetyStock,
                reorderPoint,
                needsReorder,
                suggested,
                risk,
                now,
                false,
                null);
    }

    private static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
