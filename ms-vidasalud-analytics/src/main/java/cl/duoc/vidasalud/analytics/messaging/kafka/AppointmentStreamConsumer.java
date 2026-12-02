package cl.duoc.vidasalud.analytics.messaging.kafka;

import cl.duoc.vidasalud.analytics.dto.AppointmentStreamEvent;
import cl.duoc.vidasalud.analytics.service.ClinicalAnalyticsService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumidor Kafka del tópico vidasalud.appointments.events.
 * Usa su propio Consumer Group para balancear particiones entre réplicas sin interferir con otros microservicios.
 */
@Component
@ConditionalOnProperty(name = "vidasalud.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class AppointmentStreamConsumer {
    private static final Logger log = LoggerFactory.getLogger(AppointmentStreamConsumer.class);

    private final ClinicalAnalyticsService analyticsService;

    public AppointmentStreamConsumer(ClinicalAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @KafkaListener(
            topics = "${vidasalud.kafka.topics.appointments-events}",
            groupId = "${vidasalud.kafka.consumer-groups.appointments}",
            containerFactory = "appointmentsKafkaListenerContainerFactory"
    )
    public void onAppointmentEvent(ConsumerRecord<String, AppointmentStreamEvent> record) {
        AppointmentStreamEvent event = record.value();
        if (event == null) {
            throw new IllegalArgumentException("Mensaje nulo recibido en tópico " + record.topic());
        }
        if ("SIMULATE_FAILURE".equalsIgnoreCase(event.eventType())) {
            throw new IllegalArgumentException("Fallo simulado para verificación de DLT en Kafka");
        }
        log.debug("Consumiendo Kafka cita topic='{}' partition={} offset={} key='{}'",
                record.topic(), record.partition(), record.offset(), record.key());
        analyticsService.recordAppointmentEvent(event);
    }
}
