package cl.duoc.vidasalud.appointments.messaging.kafka;

import java.time.Instant;

/**
 * DTO tipado de métricas operacionales emitido al tópico Kafka vidasalud.analytics.metrics.
 */
public record ClinicalMetricEvent(
        String eventId,
        String metricType,
        Instant occurredAt,
        Long appointmentId,
        Long serviceId,
        Long boxId,
        String status,
        Integer remainingSlots,
        int delta
) {}
