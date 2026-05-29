package org.example.redirect.publisher;

import org.example.common.kafka.ClickEvent;
import org.example.common.kafka.KafkaTopics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
public class ClickEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(ClickEventPublisher.class);

    private final KafkaTemplate<String, ClickEvent> kafkaTemplate;

    public ClickEventPublisher(KafkaTemplate<String, ClickEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Async("clickEventExecutor")
    public void publish(ClickEvent event) {
        kafkaTemplate.send(KafkaTopics.CLICK_EVENTS, event.shortCode(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.warn("Failed to publish click event for {}: {}", event.shortCode(), ex.getMessage());
                    }
                });
    }
}
