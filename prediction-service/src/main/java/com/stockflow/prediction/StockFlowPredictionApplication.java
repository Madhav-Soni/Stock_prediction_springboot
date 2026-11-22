package com.stockflow.prediction;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class StockFlowPredictionApplication {
    public static void main(String[] args) {
        SpringApplication.run(StockFlowPredictionApplication.class, args);
    }
}
