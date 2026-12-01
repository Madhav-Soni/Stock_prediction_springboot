package com.stockflow.prediction.messaging;

import com.stockflow.prediction.entity.ForecastResult;
import com.stockflow.prediction.repository.ForecastResultRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Listens for low-stock alerts published by the Inventory Service.
 *
 * When a product falls at or below its reorder level, this consumer
 * saves a lightweight "alert forecast" record to the prediction database,
 * demonstrating asynchronous cross-service communication.
 */
@Component
public class LowStockAlertConsumer {

    private static final Logger log = LoggerFactory.getLogger(LowStockAlertConsumer.class);

    private final ForecastResultRepository forecastResultRepository;

    public LowStockAlertConsumer(ForecastResultRepository forecastResultRepository) {
        this.forecastResultRepository = forecastResultRepository;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE)
    public void handleLowStockAlert(LowStockEvent event) {
        log.warn("LOW-STOCK ALERT received: product={} sku={} onHand={} reorderLevel={}",
                event.productId(), event.sku(), event.quantityOnHand(), event.reorderLevel());

        // Persist an alert-triggered forecast record so there is DB evidence of the event.
        ForecastResult alertRecord = new ForecastResult(
                event.productId(),
                event.sku(),
                event.productName(),
                event.quantityOnHand(),
                event.reorderLevel(),
                0,   // analysisWindowDays — not calculated for alert record
                0,   // totalDemandInWindow
                0.0, // averageDailyDemand
                0.0, // recentAverageDailyDemand
                "LOW_STOCK_ALERT",  // trend field re-used as event type marker
                0,   // forecastHorizonDays
                0,   // forecastDemand
                null, // daysUntilStockout
                0,   // leadTimeDays
                0,   // safetyStock
                event.reorderLevel(), // reorderPoint = reorderLevel
                true,  // needsReorder = true (that's why alert fired)
                0,   // suggestedReorderQuantity (no history available here)
                "HIGH", // stockoutRisk
                event.occurredAt() != null ? event.occurredAt() : Instant.now(),
                "system:low-stock-alert:" + event.triggeredBy()
        );

        forecastResultRepository.save(alertRecord);
        log.info("Saved low-stock alert record for product {} to prediction DB.", event.productId());
    }
}
