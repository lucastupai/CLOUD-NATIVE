package cl.duoc.vidasalud.catalog.messaging.kafka;

import cl.duoc.vidasalud.catalog.domain.event.BoxReservedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;
import java.util.UUID;

/**
 * Productor Kafka de métricas del catálogo clínico tras el commit transaccional.
 */
@Component
@ConditionalOnProperty(name = "vidasalud.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class KafkaCatalogEventListener {
    private static final Logger log = LoggerFactory.getLogger(KafkaCatalogEventListener.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String metricsTopic;

    public KafkaCatalogEventListener(KafkaTemplate<String, Object> kafkaTemplate,
                                     @Value("${vidasalud.kafka.topics.analytics-metrics}") String metricsTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.metricsTopic = metricsTopic;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onBoxReserved(BoxReservedEvent event) {
        var box = event.box();
        ClinicalMetricEvent metric = new ClinicalMetricEvent(
                UUID.randomUUID().toString(),
                "BOX_RESERVED",
                Instant.now(),
                null,
                box.serviceId(),
                box.id(),
                "RESERVED",
                box.availableSlots(),
                1
        );
        String key = "box-" + box.id();
        try {
            kafkaTemplate.send(metricsTopic, key, metric).whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Error publicando métrica de box en Kafka topic='{}' key='{}': {}",
                            metricsTopic, key, ex.getMessage(), ex);
                } else if (result != null && result.getRecordMetadata() != null) {
                    var meta = result.getRecordMetadata();
                    log.info("Kafka métrica box publicada topic='{}' partition={} offset={} boxId={}",
                            meta.topic(), meta.partition(), meta.offset(), box.id());
                }
            });
        } catch (Exception ex) {
            log.error("Excepción publicando métrica de box en Kafka: {}", ex.getMessage(), ex);
        }
    }
}
