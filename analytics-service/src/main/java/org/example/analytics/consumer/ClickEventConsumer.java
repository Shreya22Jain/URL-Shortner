package org.example.analytics.consumer;

import org.example.analytics.service.ClickAggregationService;
import org.example.common.kafka.ClickEvent;
import org.example.common.kafka.KafkaTopics;
import org.example.common.model.ClickEventEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class ClickEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ClickEventConsumer.class);

    private final ClickAggregationService aggregationService;

    public ClickEventConsumer(ClickAggregationService aggregationService) {
        this.aggregationService = aggregationService;
    }

    @KafkaListener(topics = KafkaTopics.CLICK_EVENTS, groupId = "analytics-service")
    public void consume(List<ClickEvent> events, Acknowledgment acknowledgment) {
        if (events.isEmpty()) {
            acknowledgment.acknowledge();
            return;
        }

        List<ClickEventEntity> entities = new ArrayList<>(events.size());
        for (ClickEvent event : events) {
            entities.add(new ClickEventEntity(
                    event.shortCode(),
                    event.clickedAt(),
                    event.clientIp(),
                    event.userAgent(),
                    event.referrer()
            ));
        }

        try {
            aggregationService.saveBatch(entities);
            acknowledgment.acknowledge();
        } catch (Exception ex) {
            log.error("Failed to persist {} click events", events.size(), ex);
            throw ex;
        }
    }
}
