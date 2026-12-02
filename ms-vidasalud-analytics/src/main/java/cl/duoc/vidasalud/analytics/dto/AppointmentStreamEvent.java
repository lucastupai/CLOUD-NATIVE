package cl.duoc.vidasalud.analytics.dto;

import java.time.Instant;
import java.time.OffsetDateTime;

/**
 * DTO tipado consumido desde el tópico Kafka vidasalud.appointments.events.
 */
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
