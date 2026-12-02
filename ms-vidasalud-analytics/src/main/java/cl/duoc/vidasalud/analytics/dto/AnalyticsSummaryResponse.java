package cl.duoc.vidasalud.analytics.dto;

import java.util.Map;

public record AnalyticsSummaryResponse(
        long totalAppointmentEvents,
        long totalMetricEvents,
        long boxReservations,
        Map<String, Long> eventsByStatus,
        Map<String, Long> metricsByType
) {}
