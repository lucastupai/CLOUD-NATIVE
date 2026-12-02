package cl.duoc.vidasalud.bff.controller;

import cl.duoc.vidasalud.bff.client.AnalyticsClient;
import cl.duoc.vidasalud.bff.dto.AnalyticsDtos;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {
    private final AnalyticsClient client;

    public AnalyticsController(AnalyticsClient client) {
        this.client = client;
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA')")
    public AnalyticsDtos.Summary summary() {
        return client.getSummary();
    }

    @GetMapping("/events")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA')")
    public List<AnalyticsDtos.AppointmentEvent> events() {
        return client.listEvents();
    }

    @GetMapping("/metrics")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPCIONISTA')")
    public List<AnalyticsDtos.MetricEvent> metrics() {
        return client.listMetrics();
    }
}
