package cl.duoc.vidasalud.appointments.messaging.kafka;

import cl.duoc.vidasalud.appointments.domain.event.AppointmentCreatedEvent;
import cl.duoc.vidasalud.appointments.domain.event.AppointmentStatusChangedEvent;
import cl.duoc.vidasalud.appointments.dto.AppointmentResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;
import java.util.UUID;

/**
 * Productor Kafka desacoplado de la capa de negocio.
 * Escucha eventos de dominio tras el commit transaccional y publica DTOs tipados
 * en los dos tópicos configurados (eventos de citas y métricas analíticas).
 */
@Component
@ConditionalOnProperty(name = "vidasalud.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class KafkaAppointmentEventListener {
    private static final Logger log = LoggerFactory.getLogger(KafkaAppointmentEventListener.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final AppointmentsKafkaProperties properties;

    public KafkaAppointmentEventListener(KafkaTemplate<String, Object> kafkaTemplate,
                                         AppointmentsKafkaProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onAppointmentCreated(AppointmentCreatedEvent event) {
        AppointmentResponse appt = event.appointment();
        Instant now = Instant.now();

        AppointmentStreamEvent streamEvent = new AppointmentStreamEvent(
                UUID.randomUUID().toString(),
                "APPOINTMENT_CREATED",
                now,
                appt.id(),
                appt.patientId(),
                appt.patientName(),
                appt.serviceId(),
                appt.boxId(),
                null,
                appt.status(),
                appt.scheduledAt()
        );
        send(properties.topics().appointmentsEvents(), String.valueOf(appt.id()), streamEvent);

        ClinicalMetricEvent metricEvent = new ClinicalMetricEvent(
                UUID.randomUUID().toString(),
                "APPOINTMENT_REQUESTED_METRIC",
                now,
                appt.id(),
                appt.serviceId(),
                appt.boxId(),
                appt.status().name(),
                null,
                1
        );
        send(properties.topics().analyticsMetrics(), "service-" + appt.serviceId(), metricEvent);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onAppointmentStatusChanged(AppointmentStatusChangedEvent event) {
        AppointmentResponse appt = event.appointment();
        Instant now = Instant.now();

        AppointmentStreamEvent streamEvent = new AppointmentStreamEvent(
                UUID.randomUUID().toString(),
                "APPOINTMENT_STATUS_CHANGED",
                now,
                appt.id(),
                appt.patientId(),
                appt.patientName(),
                appt.serviceId(),
                appt.boxId(),
                event.previousStatus(),
                event.newStatus(),
                appt.scheduledAt()
        );
        send(properties.topics().appointmentsEvents(), String.valueOf(appt.id()), streamEvent);

        ClinicalMetricEvent metricEvent = new ClinicalMetricEvent(
                UUID.randomUUID().toString(),
                "APPOINTMENT_STATUS_METRIC",
                now,
                appt.id(),
                appt.serviceId(),
                appt.boxId(),
                event.newStatus().name(),
                null,
                1
        );
        send(properties.topics().analyticsMetrics(), "service-" + appt.serviceId(), metricEvent);
    }

    private void send(String topic, String key, Object payload) {
        try {
            kafkaTemplate.send(topic, key, payload).whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Error publicando en Kafka topic='{}' key='{}': {}", topic, key, ex.getMessage(), ex);
                } else if (result != null && result.getRecordMetadata() != null) {
                    var meta = result.getRecordMetadata();
                    log.info("Kafka publicado topic='{}' partition={} offset={} key='{}'",
                            meta.topic(), meta.partition(), meta.offset(), key);
                }
            });
        } catch (Exception ex) {
            log.error("Excepción síncrona publicando en Kafka topic='{}' key='{}': {}", topic, key, ex.getMessage(), ex);
        }
    }
}
