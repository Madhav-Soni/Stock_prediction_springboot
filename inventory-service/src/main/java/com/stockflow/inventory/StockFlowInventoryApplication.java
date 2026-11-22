package com.stockflow.inventory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class StockFlowInventoryApplication {
    public static void main(String[] args) {
        SpringApplication.run(StockFlowInventoryApplication.class, args);
    }
}
