package com.example.rabbit_mq.config;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Queue;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RabbitMqTopologyConfigTest {
    private final RabbitMqTopologyConfig config = new RabbitMqTopologyConfig(
            new RabbitMqTopologyProperties(
                    new RabbitMqTopologyProperties.Exchange("ventas360.sales.topic"),
                    new RabbitMqTopologyProperties.Queues("sales.queue", "mail.queue", "audit.queue"),
                    new RabbitMqTopologyProperties.Dlx("ventas360.dlx"),
                    new RabbitMqTopologyProperties.Dlq("sales.dlq", "mail.dlq", "audit.dlq")));

    @Test
    void declaresThreeQueuesWithDistinctDeadLetterDestinations() {
        List<Queue> queues = List.of(config.salesQueue(), config.mailQueue(), config.auditQueue());
        assertThat(queues).extracting(Queue::getName).containsExactly("sales.queue", "mail.queue", "audit.queue");
        assertThat(queues).allSatisfy(queue -> assertThat(queue.getArguments())
                .containsEntry("x-dead-letter-exchange", "ventas360.dlx"));
        assertThat(queues).extracting(queue -> queue.getArguments().get("x-dead-letter-routing-key"))
                .containsExactly("sales.dlq", "mail.dlq", "audit.dlq");
    }

    @Test
    void routesNormalSalesThroughTopicAndDeadLettersThroughDirect() {
        var topic = config.salesTopicExchange();
        var direct = config.dlxExchange();
        assertThat(topic.getType()).isEqualTo("topic");
        assertThat(direct.getType()).isEqualTo("direct");
        assertThat(List.of(config.salesBinding(config.salesQueue(), topic),
                          config.mailBinding(config.mailQueue(), topic), config.auditBinding(config.auditQueue(), topic)))
                .extracting(Binding::getRoutingKey).containsExactly("sales.requested", "sales.requested", "sales.#");
        assertThat(List.of(config.salesDlqBinding(config.salesDlq(), direct),
                          config.mailDlqBinding(config.mailDlq(), direct), config.auditDlqBinding(config.auditDlq(), direct)))
                .extracting(Binding::getRoutingKey).containsExactly("sales.dlq", "mail.dlq", "audit.dlq");
    }
}
