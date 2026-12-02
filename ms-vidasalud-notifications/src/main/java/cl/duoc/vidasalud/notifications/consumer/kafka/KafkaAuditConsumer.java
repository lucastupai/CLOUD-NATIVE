package cl.duoc.vidasalud.notifications.consumer.kafka;

import cl.duoc.vidasalud.notifications.service.AuditTrailService;
import cl.duoc.vidasalud.notifications.service.IdempotencyGuard;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Segundo Consumer Group independiente sobre el tópico vidasalud.appointments.events.
 * Permite dividir responsabilidades entre Analítica (ms-vidasalud-analytics) y Auditoría (ms-vidasalud-notifications).
 */
@Component
@ConditionalOnProperty(name = "vidasalud.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class KafkaAuditConsumer {
    private static final Logger log = LoggerFactory.getLogger(KafkaAuditConsumer.class);

    private final AuditTrailService auditTrailService;
    private final IdempotencyGuard idempotencyGuard;

    public KafkaAuditConsumer(AuditTrailService auditTrailService, IdempotencyGuard idempotencyGuard) {
        this.auditTrailService = auditTrailService;
        this.idempotencyGuard = idempotencyGuard;
    }

    @KafkaListener(
            topics = "${vidasalud.kafka.topics.appointments-events}",
            groupId = "${vidasalud.kafka.consumer-groups.audit-trail}",
            containerFactory = "auditKafkaListenerContainerFactory"
    )
    public void onAppointmentStreamEvent(ConsumerRecord<String, AppointmentStreamEvent> record) {
        AppointmentStreamEvent event = record.value();
        if (event == null) {
            throw new IllegalArgumentException("Mensaje Kafka nulo recibido en auditoría");
        }
        if (!idempotencyGuard.tryAcquire("KafkaAudit", event.eventId())) {
            log.warn("Evento Kafka duplicado descartado en auditoría eventId={}", event.eventId());
            return;
        }
        auditTrailService.recordAuditEvent(
                event.eventId(),
                event.eventType(),
                event.appointmentId(),
                event.currentStatus()
        );
    }
}
