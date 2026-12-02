package cl.duoc.vidasalud.notifications.consumer.kafka;

import java.time.Instant;
import java.time.OffsetDateTime;

public record AppointmentStreamEvent(
        String eventId,
        String eventType,
        Instant occurredAt,
        Long appointmentId,
        String patientId,
        String patientName,
        Long serviceId,
        Long boxId,
        String previousStatus,
        String currentStatus,
        OffsetDateTime scheduledAt
) {}
