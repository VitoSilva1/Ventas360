package com.example.rabbit_mq.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(RabbitMqTopologyProperties.class)
public class RabbitMqTopologyConfig {

    public static final String SALE_REQUESTED = "sales.requested";

    private final RabbitMqTopologyProperties properties;

    public RabbitMqTopologyConfig(RabbitMqTopologyProperties properties) {
        this.properties = properties;
    }

    // --- Main exchange ---

    @Bean
    public TopicExchange salesTopicExchange() {
        return new TopicExchange(properties.exchange().salesTopic());
    }

    // --- Dead-letter exchange ---

    @Bean
    public DirectExchange dlxExchange() {
        return new DirectExchange(properties.dlx().name());
    }

    // --- Dead-letter queues ---

    @Bean
    public Queue salesDlq() {
        return QueueBuilder.durable(properties.dlq().sales()).build();
    }

    @Bean
    public Queue mailDlq() {
        return QueueBuilder.durable(properties.dlq().mail()).build();
    }

    // --- DLQ bindings ---

    @Bean
    public Binding salesDlqBinding(Queue salesDlq, DirectExchange dlxExchange) {
        return BindingBuilder.bind(salesDlq).to(dlxExchange).with(properties.dlq().sales());
    }

    @Bean
    public Binding mailDlqBinding(Queue mailDlq, DirectExchange dlxExchange) {
        return BindingBuilder.bind(mailDlq).to(dlxExchange).with(properties.dlq().mail());
    }

    // --- Main queues (with x-dead-letter-exchange args) ---

    @Bean
    public Queue salesQueue() {
        return QueueBuilder.durable(properties.queues().sales())
                .withArgument("x-dead-letter-exchange", properties.dlx().name())
                .withArgument("x-dead-letter-routing-key", properties.dlq().sales())
                .build();
    }

    @Bean
    public Queue mailQueue() {
        return QueueBuilder.durable(properties.queues().mail())
                .withArgument("x-dead-letter-exchange", properties.dlx().name())
                .withArgument("x-dead-letter-routing-key", properties.dlq().mail())
                .build();
    }

    // --- Main queue bindings ---

    @Bean
    public Binding salesBinding(Queue salesQueue, TopicExchange salesTopicExchange) {
        return BindingBuilder.bind(salesQueue).to(salesTopicExchange).with(SALE_REQUESTED);
    }

    @Bean
    public Binding mailBinding(Queue mailQueue, TopicExchange salesTopicExchange) {
        return BindingBuilder.bind(mailQueue).to(salesTopicExchange).with(SALE_REQUESTED);
    }

    @Bean
    public Queue auditQueue() {
        return QueueBuilder.durable(properties.queues().audit())
                .deadLetterExchange(properties.dlx().name())
                .deadLetterRoutingKey(properties.dlq().audit())
                .build();
    }

    @Bean
    public Queue auditDlq() {
        return QueueBuilder.durable(properties.dlq().audit()).build();
    }

    @Bean
    public Binding auditBinding(Queue auditQueue, TopicExchange salesTopicExchange) {
        return BindingBuilder.bind(auditQueue).to(salesTopicExchange).with("sales.#");
    }

    @Bean
    public Binding auditDlqBinding(Queue auditDlq, DirectExchange dlxExchange) {
        return BindingBuilder.bind(auditDlq).to(dlxExchange).with(properties.dlq().audit());
    }
}
