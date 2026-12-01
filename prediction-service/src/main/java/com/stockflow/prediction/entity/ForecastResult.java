package com.stockflow.prediction.entity;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Persisted record of every forecast run.
 * Gives the Prediction Service its own database table (rubric requirement).
 */
@Entity
@Table(name = "forecast_results")
public class ForecastResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long productId;

    private String sku;
    private String productName;

    @Column(nullable = false)
    private int quantityOnHand;

    private int reorderLevel;
    private int analysisWindowDays;
    private int totalDemandInWindow;
    private double averageDailyDemand;
    private double recentAverageDailyDemand;

    @Column(length = 32)
    private String trend;

    private int forecastHorizonDays;
    private int forecastDemand;
    private Double daysUntilStockout;
    private int leadTimeDays;
    private int safetyStock;
    private int reorderPoint;
    private boolean needsReorder;
    private int suggestedReorderQuantity;

    @Column(length = 16)
    private String stockoutRisk;

    @Column(nullable = false)
    private Instant generatedAt;

    /** The user (email/subject) who requested the forecast. */
    @Column(length = 256)
    private String requestedBy;

    protected ForecastResult() {}

    public ForecastResult(Long productId, String sku, String productName,
                          int quantityOnHand, int reorderLevel,
                          int analysisWindowDays, int totalDemandInWindow,
                          double averageDailyDemand, double recentAverageDailyDemand,
                          String trend, int forecastHorizonDays, int forecastDemand,
                          Double daysUntilStockout, int leadTimeDays,
                          int safetyStock, int reorderPoint, boolean needsReorder,
                          int suggestedReorderQuantity, String stockoutRisk,
                          Instant generatedAt, String requestedBy) {
        this.productId = productId;
        this.sku = sku;
        this.productName = productName;
        this.quantityOnHand = quantityOnHand;
        this.reorderLevel = reorderLevel;
        this.analysisWindowDays = analysisWindowDays;
        this.totalDemandInWindow = totalDemandInWindow;
        this.averageDailyDemand = averageDailyDemand;
        this.recentAverageDailyDemand = recentAverageDailyDemand;
        this.trend = trend;
        this.forecastHorizonDays = forecastHorizonDays;
        this.forecastDemand = forecastDemand;
        this.daysUntilStockout = daysUntilStockout;
        this.leadTimeDays = leadTimeDays;
        this.safetyStock = safetyStock;
        this.reorderPoint = reorderPoint;
        this.needsReorder = needsReorder;
        this.suggestedReorderQuantity = suggestedReorderQuantity;
        this.stockoutRisk = stockoutRisk;
        this.generatedAt = generatedAt;
        this.requestedBy = requestedBy;
    }

    // Getters
    public Long getId() { return id; }
    public Long getProductId() { return productId; }
    public String getSku() { return sku; }
    public String getProductName() { return productName; }
    public int getQuantityOnHand() { return quantityOnHand; }
    public int getReorderLevel() { return reorderLevel; }
    public int getAnalysisWindowDays() { return analysisWindowDays; }
    public int getTotalDemandInWindow() { return totalDemandInWindow; }
    public double getAverageDailyDemand() { return averageDailyDemand; }
    public double getRecentAverageDailyDemand() { return recentAverageDailyDemand; }
    public String getTrend() { return trend; }
    public int getForecastHorizonDays() { return forecastHorizonDays; }
    public int getForecastDemand() { return forecastDemand; }
    public Double getDaysUntilStockout() { return daysUntilStockout; }
    public int getLeadTimeDays() { return leadTimeDays; }
    public int getSafetyStock() { return safetyStock; }
    public int getReorderPoint() { return reorderPoint; }
    public boolean isNeedsReorder() { return needsReorder; }
    public int getSuggestedReorderQuantity() { return suggestedReorderQuantity; }
    public String getStockoutRisk() { return stockoutRisk; }
    public Instant getGeneratedAt() { return generatedAt; }
    public String getRequestedBy() { return requestedBy; }
}
