package com.stockflow.inventory.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declares the RabbitMQ exchange, queue and binding for low-stock alerts.
 *
 * Exchange : stockflow.events  (topic)
 * Routing key: inventory.low-stock
 * Queue   : stockflow.low-stock-alerts
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE       = "stockflow.events";
    public static final String ROUTING_KEY    = "inventory.low-stock";
    public static final String QUEUE          = "stockflow.low-stock-alerts";

    @Bean
    public TopicExchange stockflowExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue lowStockQueue() {
        // durable = true so the queue survives a RabbitMQ restart
        return new Queue(QUEUE, true);
    }

    @Bean
    public Binding lowStockBinding(Queue lowStockQueue, TopicExchange stockflowExchange) {
        return BindingBuilder.bind(lowStockQueue).to(stockflowExchange).with(ROUTING_KEY);
    }

    /** Serialize / deserialize messages as JSON. */
    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
