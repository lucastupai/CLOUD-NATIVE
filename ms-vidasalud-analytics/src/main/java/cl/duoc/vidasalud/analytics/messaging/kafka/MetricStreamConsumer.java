package cl.duoc.vidasalud.analytics.messaging.kafka;

import cl.duoc.vidasalud.analytics.dto.ClinicalMetricEvent;
import cl.duoc.vidasalud.analytics.service.ClinicalAnalyticsService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumidor Kafka del tópico vidasalud.analytics.metrics.
 */
@Component
@ConditionalOnProperty(name = "vidasalud.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class MetricStreamConsumer {
    private static final Logger log = LoggerFactory.getLogger(MetricStreamConsumer.class);

    private final ClinicalAnalyticsService analyticsService;

    public MetricStreamConsumer(ClinicalAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @KafkaListener(
            topics = "${vidasalud.kafka.topics.analytics-metrics}",
            groupId = "${vidasalud.kafka.consumer-groups.metrics}",
            containerFactory = "metricsKafkaListenerContainerFactory"
    )
    public void onMetricEvent(ConsumerRecord<String, ClinicalMetricEvent> record) {
        ClinicalMetricEvent event = record.value();
        if (event == null) {
            throw new IllegalArgumentException("Métrica nula recibida en tópico " + record.topic());
        }
        if ("SIMULATE_FAILURE".equalsIgnoreCase(event.metricType())) {
            throw new IllegalArgumentException("Fallo simulado para verificación de DLT en tópico de métricas");
        }
        log.debug("Consumiendo Kafka métrica topic='{}' partition={} offset={} key='{}'",
                record.topic(), record.partition(), record.offset(), record.key());
        analyticsService.recordMetricEvent(event);
    }
}
