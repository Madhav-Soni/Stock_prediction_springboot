package com.stockflow.prediction.service;

import com.stockflow.prediction.client.InventoryClient;
import com.stockflow.prediction.dto.ForecastResponse;
import com.stockflow.prediction.dto.InventoryMovement;
import com.stockflow.prediction.dto.InventoryProduct;
import com.stockflow.prediction.exception.BadRequestException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class PredictionService {
    private final InventoryClient inventoryClient;
    private final DemandForecastService forecastService;

    public PredictionService(InventoryClient inventoryClient, DemandForecastService forecastService) {
        this.inventoryClient = inventoryClient;
        this.forecastService = forecastService;
    }

    public ForecastResponse forecast(Long productId, int days, int horizonDays, int leadTimeDays, String authorization) {
        requireRange("days", days, 7, 365);
        requireRange("horizonDays", horizonDays, 1, 90);
        requireRange("leadTimeDays", leadTimeDays, 0, 90);

        Instant now = Instant.now();
        InventoryProduct product = inventoryClient.getProduct(productId, authorization);
        Instant since = now.atZone(ZoneOffset.UTC).toLocalDate()
                .minusDays(days - 1L)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();
        List<InventoryMovement> movements = inventoryClient.getMovementsSince(productId, since, authorization);
        return forecastService.forecast(product, movements, days, horizonDays, leadTimeDays, now);
    }

    private static void requireRange(String name, int value, int min, int max) {
        if (value < min || value > max) {
            throw new BadRequestException(name + " must be between " + min + " and " + max + ".");
        }
    }
}
