package com.stockflow.prediction.service;

import com.stockflow.prediction.dto.ForecastResponse;
import com.stockflow.prediction.dto.InventoryMovement;
import com.stockflow.prediction.dto.InventoryProduct;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DemandForecastServiceTest {
    private static final Instant NOW = Instant.parse("2026-11-22T10:00:00Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 22);

    private final DemandForecastService service = new DemandForecastService();

    private static Instant daysAgo(int days) {
        return TODAY.minusDays(days).atTime(LocalTime.NOON).toInstant(ZoneOffset.UTC);
    }

    private static InventoryProduct product(int onHand, int createdDaysAgo) {
        return new InventoryProduct(1L, "PEN-001", "Blue Pen", onHand, 10, daysAgo(createdDaysAgo));
    }

    private static InventoryMovement movement(String type, int quantity, int daysAgo) {
        return new InventoryMovement(1L, type, quantity, 0, daysAgo(daysAgo));
    }

    private static List<InventoryMovement> dailyOut(int quantity, int numberOfDays) {
        List<InventoryMovement> movements = new ArrayList<>();
        for (int i = 0; i < numberOfDays; i++) {
            movements.add(movement("OUT", quantity, i));
        }
        return movements;
    }

    @Test
    void steadyDemandGivesAverageForecastAndReorderAdvice() {
        ForecastResponse result = service.forecast(product(50, 40), dailyOut(10, 30), 30, 14, 7, NOW);

        assertThat(result.analysisWindowDays()).isEqualTo(30);
        assertThat(result.totalDemandInWindow()).isEqualTo(300);
        assertThat(result.averageDailyDemand()).isEqualTo(10.0);
        assertThat(result.trend()).isEqualTo("STABLE");
        assertThat(result.forecastDemand()).isEqualTo(140);
        assertThat(result.daysUntilStockout()).isEqualTo(5.0);
        assertThat(result.safetyStock()).isZero();
        assertThat(result.reorderPoint()).isEqualTo(70);
        assertThat(result.needsReorder()).isTrue();
        assertThat(result.suggestedReorderQuantity()).isEqualTo(160);
        assertThat(result.stockoutRisk()).isEqualTo("HIGH");
    }

    @Test
    void noOutMovementsMeansNoDemandAndNoReorder() {
        List<InventoryMovement> movements = List.of(movement("IN", 100, 3));

        ForecastResponse result = service.forecast(product(50, 40), movements, 30, 14, 7, NOW);

        assertThat(result.averageDailyDemand()).isZero();
        assertThat(result.trend()).isEqualTo("NO_DEMAND");
        assertThat(result.daysUntilStockout()).isNull();
        assertThat(result.needsReorder()).isFalse();
        assertThat(result.suggestedReorderQuantity()).isZero();
        assertThat(result.stockoutRisk()).isEqualTo("NONE");
    }

    @Test
    void stockInMovementsAreIgnored() {
        List<InventoryMovement> movements = new ArrayList<>(dailyOut(10, 30));
        movements.add(movement("IN", 500, 2));

        ForecastResponse result = service.forecast(product(50, 40), movements, 30, 14, 7, NOW);

        assertThat(result.totalDemandInWindow()).isEqualTo(300);
    }

    @Test
    void newProductOnlyUsesDaysSinceItWasCreated() {
        ForecastResponse result = service.forecast(product(100, 4), dailyOut(10, 5), 30, 14, 7, NOW);

        assertThat(result.analysisWindowDays()).isEqualTo(5);
        assertThat(result.averageDailyDemand()).isEqualTo(10.0);
        assertThat(result.trend()).isEqualTo("INSUFFICIENT_DATA");
    }

    @Test
    void movementsOutsideTheWindowAreIgnored() {
        List<InventoryMovement> movements = new ArrayList<>(dailyOut(10, 30));
        movements.add(movement("OUT", 1000, 45));

        ForecastResponse result = service.forecast(product(500, 90), movements, 30, 14, 7, NOW);

        assertThat(result.totalDemandInWindow()).isEqualTo(300);
    }

    @Test
    void plentyOfStockIsLowRiskAndNeedsNoReorder() {
        ForecastResponse result = service.forecast(product(1000, 40), dailyOut(10, 30), 30, 14, 7, NOW);

        assertThat(result.daysUntilStockout()).isEqualTo(100.0);
        assertThat(result.stockoutRisk()).isEqualTo("LOW");
        assertThat(result.needsReorder()).isFalse();
        assertThat(result.suggestedReorderQuantity()).isZero();
    }
}
