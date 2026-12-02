package cl.duoc.vidasalud.analytics.controller;

import cl.duoc.vidasalud.analytics.domain.AppointmentAnalyticsRecord;
import cl.duoc.vidasalud.analytics.domain.ClinicalMetricRecord;
import cl.duoc.vidasalud.analytics.dto.AnalyticsSummaryResponse;
import cl.duoc.vidasalud.analytics.service.ClinicalAnalyticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {
    private final ClinicalAnalyticsService service;

    public AnalyticsController(ClinicalAnalyticsService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public AnalyticsSummaryResponse summary() {
        return service.getSummary();
    }

    @GetMapping("/events")
    public List<AppointmentAnalyticsRecord> recentEvents() {
        return service.listRecentAppointmentEvents();
    }

    @GetMapping("/metrics")
    public List<ClinicalMetricRecord> recentMetrics() {
        return service.listRecentMetrics();
    }
}
