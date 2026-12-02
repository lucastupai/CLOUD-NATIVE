package cl.duoc.vidasalud.analytics.dto;

import java.time.Instant;

/**
 * DTO tipado consumido desde el tópico Kafka vidasalud.analytics.metrics.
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
