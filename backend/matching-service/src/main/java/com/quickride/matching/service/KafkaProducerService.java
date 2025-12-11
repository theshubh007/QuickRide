package com.quickride.matching.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaProducerService {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void sendEvent(String topic, String key, Object event) {
        log.debug("Sending event to topic: {} with key: {}", topic, key);
        kafkaTemplate.send(topic, key, event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to send event to topic: {}", topic, ex);
                    } else {
                        log.info("Event sent successfully to topic: {} with offset: {}", 
                                topic, result.getRecordMetadata().offset());
                    }
                });
    }
}
