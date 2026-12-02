package cl.duoc.vidasalud.bff.dto;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Map;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    public record Summary(
            long totalAppointmentEvents,
            long totalMetricEvents,
            long boxReservations,
            Map<String, Long> eventsByStatus,
            Map<String, Long> metricsByType
    ) {}

    public record AppointmentEvent(
            Long id,
            String eventId,
            String eventType,
            Instant occurredAt,
            Long appointmentId,
            String patientId,
            Long serviceId,
            Long boxId,
            String previousStatus,
            String currentStatus,
            OffsetDateTime scheduledAt,
            Instant processedAt
    ) {}

    public record MetricEvent(
            Long id,
            String eventId,
            String metricType,
            Instant occurredAt,
            Long appointmentId,
            Long serviceId,
            Long boxId,
            String status,
            Integer remainingSlots,
            int delta,
            Instant processedAt
    ) {}
}
