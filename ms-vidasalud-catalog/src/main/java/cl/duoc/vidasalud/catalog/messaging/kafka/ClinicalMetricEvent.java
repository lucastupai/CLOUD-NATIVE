package cl.duoc.vidasalud.catalog.messaging.kafka;

import java.time.Instant;

/**
 * DTO tipado de métricas de ocupación de boxes emitido hacia Kafka.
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
