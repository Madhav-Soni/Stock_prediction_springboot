package com.stockflow.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class StockFlowAuthApplication {
    public static void main(String[] args) {
        SpringApplication.run(StockFlowAuthApplication.class, args);
    }
}
