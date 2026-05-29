package org.example.redirect.config;

import org.example.common.kafka.ClickEvent;
import org.apache.kafka.clients.admin.NewTopic;
import org.example.common.kafka.KafkaTopics;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

@Configuration
public class KafkaProducerConfig {

    @Bean
    public KafkaTemplate<String, ClickEvent> clickEventKafkaTemplate(
            ProducerFactory<String, ClickEvent> producerFactory) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    public NewTopic clickEventsTopic() {
        return TopicBuilder.name(KafkaTopics.CLICK_EVENTS)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
