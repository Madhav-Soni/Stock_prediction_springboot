package com.stockflow.prediction.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Mirror of the inventory-service RabbitMQ topology.
 * The prediction service listens on the same queue.
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE    = "stockflow.events";
    public static final String ROUTING_KEY = "inventory.low-stock";
    public static final String QUEUE       = "stockflow.low-stock-alerts";

    @Bean
    public TopicExchange stockflowExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue lowStockQueue() {
        return new Queue(QUEUE, true);
    }

    @Bean
    public Binding lowStockBinding(Queue lowStockQueue, TopicExchange stockflowExchange) {
        return BindingBuilder.bind(lowStockQueue).to(stockflowExchange).with(ROUTING_KEY);
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
                                         Jackson2JsonMessageConverter messageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter);
        return template;
    }
}
