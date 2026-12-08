package com.example.rabbit_mq.service;

import com.example.rabbit_mq.dto.SaleEventDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class SalesAuditListener {
    private static final Logger log = LoggerFactory.getLogger(SalesAuditListener.class);

    @RabbitListener(queues = "${rabbitmq.ventas360.queues.audit}",
                    autoStartup = "${rabbitmq.ventas360.audit.enabled:true}")
    public void record(SaleEventDto event) {
        if (event == null || event.saleId() == null || event.saleDate() == null
                || event.items() == null || event.items().isEmpty()) {
            throw new AmqpRejectAndDontRequeueException("Incomplete sale audit event");
        }
        log.info("Sale request audited saleId={} items={}", event.saleId(), event.items().size());
    }
}
