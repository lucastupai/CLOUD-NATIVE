package cl.duoc.vidasalud.analytics.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "analytics_clinical_metrics", uniqueConstraints = {
        @UniqueConstraint(name = "uk_analytics_metric_event_id", columnNames = "eventId")
})
public class ClinicalMetricRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String eventId;

    @Column(nullable = false, length = 60)
    private String metricType;

    @Column(nullable = false)
    private Instant occurredAt;

    private Long appointmentId;
    private Long serviceId;
    private Long boxId;

    @Column(length = 40)
    private String status;

    private Integer remainingSlots;

    @Column(nullable = false)
    private int delta;

    @Column(nullable = false)
    private Instant processedAt;

    @PrePersist
    void onCreate() {
        if (processedAt == null) {
            processedAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public String getMetricType() { return metricType; }
    public void setMetricType(String metricType) { this.metricType = metricType; }
    public Instant getOccurredAt() { return occurredAt; }
    public void setOccurredAt(Instant occurredAt) { this.occurredAt = occurredAt; }
    public Long getAppointmentId() { return appointmentId; }
    public void setAppointmentId(Long appointmentId) { this.appointmentId = appointmentId; }
    public Long getServiceId() { return serviceId; }
    public void setServiceId(Long serviceId) { this.serviceId = serviceId; }
    public Long getBoxId() { return boxId; }
    public void setBoxId(Long boxId) { this.boxId = boxId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getRemainingSlots() { return remainingSlots; }
    public void setRemainingSlots(Integer remainingSlots) { this.remainingSlots = remainingSlots; }
    public int getDelta() { return delta; }
    public void setDelta(int delta) { this.delta = delta; }
    public Instant getProcessedAt() { return processedAt; }
    public void setProcessedAt(Instant processedAt) { this.processedAt = processedAt; }
}
