package cl.duoc.vidasalud.bff.client;

import cl.duoc.vidasalud.bff.dto.AnalyticsDtos;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;

@Component
public class AnalyticsClient extends DownstreamClientSupport {
    private final RestClient restClient;

    public AnalyticsClient(@Qualifier("analyticsRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public AnalyticsDtos.Summary getSummary() {
        try {
            return restClient.get().uri("/api/analytics/summary").retrieve().body(AnalyticsDtos.Summary.class);
        } catch (RestClientResponseException ex) {
            throw translate(ex);
        }
    }

    public List<AnalyticsDtos.AppointmentEvent> listEvents() {
        try {
            return restClient.get().uri("/api/analytics/events").retrieve().body(new ParameterizedTypeReference<>() {});
        } catch (RestClientResponseException ex) {
            throw translate(ex);
        }
    }

    public List<AnalyticsDtos.MetricEvent> listMetrics() {
        try {
            return restClient.get().uri("/api/analytics/metrics").retrieve().body(new ParameterizedTypeReference<>() {});
        } catch (RestClientResponseException ex) {
            throw translate(ex);
        }
    }
}
