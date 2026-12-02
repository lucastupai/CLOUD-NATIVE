package cl.duoc.vidasalud.analytics.messaging.kafka;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Monitor de Dead Letter Topics (DLT) de Kafka.
 * Permanece pausado por defecto (dltAutoStartup=false) para inspección en Kafka UI.
 */
@Component
@ConditionalOnProperty(name = "vidasalud.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class KafkaDltMonitorConsumer {
    private static final Logger log = LoggerFactory.getLogger(KafkaDltMonitorConsumer.class);

    @KafkaListener(
            topics = {
                    "${vidasalud.kafka.topics.appointments-events-dlt}",
                    "${vidasalud.kafka.topics.analytics-metrics-dlt}"
            },
            groupId = "${vidasalud.kafka.consumer-groups.dlt-monitor}",
            autoStartup = "${vidasalud.kafka.dlt-auto-startup:false}"
    )
    public void onDeadLetter(ConsumerRecord<String, Object> record) {
        log.warn("[KAFKA-DLT-MONITOR] Mensaje en DLT topic='{}' partition={} offset={} key='{}' value={}",
                record.topic(), record.partition(), record.offset(), record.key(), record.value());
    }
}
