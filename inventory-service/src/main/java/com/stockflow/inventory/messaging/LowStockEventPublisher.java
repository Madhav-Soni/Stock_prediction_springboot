package com.stockflow.inventory.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Publishes a {@link LowStockEvent} to the stockflow RabbitMQ topic exchange.
 */
@Component
public class LowStockEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LowStockEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public LowStockEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(LowStockEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE,
                    RabbitMQConfig.ROUTING_KEY,
                    event);
            log.info("Published low-stock event for product {} (sku={}, onHand={}, reorderLevel={})",
                    event.productId(), event.sku(), event.quantityOnHand(), event.reorderLevel());
        } catch (Exception ex) {
            // Publishing failure must NOT roll back the inventory transaction.
            log.error("Failed to publish low-stock event for product {}: {}", event.productId(), ex.getMessage());
        }
    }
}
