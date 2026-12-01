package com.stockflow.prediction.service;

import com.stockflow.prediction.client.InventoryClient;
import com.stockflow.prediction.dto.ForecastResponse;
import com.stockflow.prediction.dto.InventoryMovement;
import com.stockflow.prediction.dto.InventoryProduct;
import com.stockflow.prediction.entity.ForecastResult;
import com.stockflow.prediction.exception.BadRequestException;
import com.stockflow.prediction.exception.InventoryServiceException;
import com.stockflow.prediction.repository.ForecastResultRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

@Service
public class PredictionService {

    private static final Logger log = LoggerFactory.getLogger(PredictionService.class);

    private final InventoryClient inventoryClient;
    private final DemandForecastService forecastService;
    private final ForecastResultRepository forecastResultRepository;

    public PredictionService(InventoryClient inventoryClient,
                             DemandForecastService forecastService,
                             ForecastResultRepository forecastResultRepository) {
        this.inventoryClient = inventoryClient;
        this.forecastService = forecastService;
        this.forecastResultRepository = forecastResultRepository;
    }

    public ForecastResponse forecast(Long productId, int days, int horizonDays,
                                     int leadTimeDays, String authorization, String requestedBy) {
        requireRange("days", days, 7, 365);
        requireRange("horizonDays", horizonDays, 1, 90);
        requireRange("leadTimeDays", leadTimeDays, 0, 90);

        try {
            // --- Normal path: call Inventory Service synchronously ---
            Instant now = Instant.now();
            InventoryProduct product = inventoryClient.getProduct(productId, authorization);
            Instant since = now.atZone(ZoneOffset.UTC).toLocalDate()
                    .minusDays(days - 1L)
                    .atStartOfDay(ZoneOffset.UTC)
                    .toInstant();
            List<InventoryMovement> movements = inventoryClient.getMovementsSince(productId, since, authorization);
            ForecastResponse response = forecastService.forecast(product, movements, days, horizonDays, leadTimeDays, now);

            // Persist the fresh forecast to the prediction DB.
            forecastResultRepository.save(new ForecastResult(
                    response.productId(), response.sku(), response.name(),
                    response.quantityOnHand(), response.reorderLevel(),
                    response.analysisWindowDays(), response.totalDemandInWindow(),
                    response.averageDailyDemand(), response.recentAverageDailyDemand(),
                    response.trend(), response.forecastHorizonDays(), response.forecastDemand(),
                    response.daysUntilStockout(), response.leadTimeDays(),
                    response.safetyStock(), response.reorderPoint(), response.needsReorder(),
                    response.suggestedReorderQuantity(), response.stockoutRisk(),
                    response.generatedAt(), requestedBy
            ));

            return response;

        } catch (InventoryServiceException ex) {
            // --- Resilience fallback: Inventory is down or unreachable ---
            if (ex.getStatus() == HttpStatus.SERVICE_UNAVAILABLE
                    || ex.getStatus() == HttpStatus.BAD_GATEWAY) {

                log.warn("Inventory Service unavailable for product {}. Attempting cached fallback.", productId);

                Optional<ForecastResult> cached = forecastResultRepository
                        .findByProductIdOrderByGeneratedAtDesc(productId, PageRequest.of(0, 1))
                        .stream()
                        .findFirst();

                if (cached.isPresent()) {
                    ForecastResult c = cached.get();
                    log.info("Returning cached forecast for product {} (originally generated at {}).", productId, c.getGeneratedAt());
                    return new ForecastResponse(
                            c.getProductId(), c.getSku(), c.getProductName(),
                            c.getQuantityOnHand(), c.getReorderLevel(),
                            c.getAnalysisWindowDays(), c.getTotalDemandInWindow(),
                            c.getAverageDailyDemand(), c.getRecentAverageDailyDemand(),
                            c.getTrend(), c.getForecastHorizonDays(), c.getForecastDemand(),
                            c.getDaysUntilStockout(), c.getLeadTimeDays(),
                            c.getSafetyStock(), c.getReorderPoint(), c.isNeedsReorder(),
                            c.getSuggestedReorderQuantity(), c.getStockoutRisk(),
                            c.getGeneratedAt(),
                            true,  // fromCachedResult = true
                            "Inventory Service is currently unavailable. Showing last known forecast from " + c.getGeneratedAt() + "."
                    );
                }
            }
            // For 404, 401, 403, or no cache available — rethrow as-is.
            throw ex;
        }
    }

    /** Retrieve saved forecast history for a product. */
    public Page<ForecastResult> getForecastHistory(Long productId, Pageable pageable) {
        return forecastResultRepository.findByProductIdOrderByGeneratedAtDesc(productId, pageable);
    }

    /** Retrieve all forecasts requested by the currently logged-in user. */
    public Page<ForecastResult> getForecastHistoryByUser(String requestedBy, Pageable pageable) {
        return forecastResultRepository.findByRequestedByOrderByGeneratedAtDesc(requestedBy, pageable);
    }

    private static void requireRange(String name, int value, int min, int max) {
        if (value < min || value > max) {
            throw new BadRequestException(name + " must be between " + min + " and " + max + ".");
        }
    }
}
