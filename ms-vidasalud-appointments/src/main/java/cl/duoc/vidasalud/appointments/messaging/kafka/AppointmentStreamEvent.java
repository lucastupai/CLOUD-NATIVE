package cl.duoc.vidasalud.appointments.messaging.kafka;

import cl.duoc.vidasalud.appointments.domain.AppointmentStatus;

import java.time.Instant;
import java.time.OffsetDateTime;

/**
 * DTO tipado emitido al tópico Kafka vidasalud.appointments.events.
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
        AppointmentStatus previousStatus,
        AppointmentStatus currentStatus,
        OffsetDateTime scheduledAt
) {}
