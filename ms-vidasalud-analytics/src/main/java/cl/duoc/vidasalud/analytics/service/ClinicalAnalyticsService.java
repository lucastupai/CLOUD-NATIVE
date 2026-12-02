package cl.duoc.vidasalud.analytics.service;

import cl.duoc.vidasalud.analytics.domain.AppointmentAnalyticsRecord;
import cl.duoc.vidasalud.analytics.domain.ClinicalMetricRecord;
import cl.duoc.vidasalud.analytics.dto.AnalyticsSummaryResponse;
import cl.duoc.vidasalud.analytics.dto.AppointmentStreamEvent;
import cl.duoc.vidasalud.analytics.dto.ClinicalMetricEvent;
import cl.duoc.vidasalud.analytics.repository.AppointmentAnalyticsRepository;
import cl.duoc.vidasalud.analytics.repository.ClinicalMetricRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Servicio de dominio analítico.
 * Valida payloads, aplica idempotencia y consolida métricas clínicas sin acoplamiento a Kafka.
 */
@Service
@Transactional
public class ClinicalAnalyticsService {
    private static final Logger log = LoggerFactory.getLogger(ClinicalAnalyticsService.class);
    private static final List<String> TRACKED_STATUSES = List.of(
            "SOLICITADA", "CONFIRMADA", "EN_ESPERA", "EN_ATENCION", "CERRADA", "CANCELADA"
    );

    private final AppointmentAnalyticsRepository appointmentRepo;
    private final ClinicalMetricRepository metricRepo;

    public ClinicalAnalyticsService(AppointmentAnalyticsRepository appointmentRepo,
                                    ClinicalMetricRepository metricRepo) {
        this.appointmentRepo = appointmentRepo;
        this.metricRepo = metricRepo;
    }

    public boolean recordAppointmentEvent(AppointmentStreamEvent event) {
        validateAppointmentEvent(event);
        if (appointmentRepo.existsByEventId(event.eventId())) {
            log.warn("Evento analítico de cita duplicado descartado eventId={}", event.eventId());
            return false;
        }
        AppointmentAnalyticsRecord record = new AppointmentAnalyticsRecord();
        record.setEventId(event.eventId());
        record.setEventType(event.eventType());
        record.setOccurredAt(event.occurredAt() != null ? event.occurredAt() : Instant.now());
        record.setAppointmentId(event.appointmentId());
        record.setPatientId(event.patientId());
        record.setServiceId(event.serviceId());
        record.setBoxId(event.boxId());
        record.setPreviousStatus(event.previousStatus());
        record.setCurrentStatus(event.currentStatus());
        record.setScheduledAt(event.scheduledAt());
        appointmentRepo.save(record);

        log.info("[ANALYTICS-APPT] Registrado eventId={} cita=#{} tipo={} estado={}",
                event.eventId(), event.appointmentId(), event.eventType(), event.currentStatus());
        return true;
    }

    public boolean recordMetricEvent(ClinicalMetricEvent event) {
        validateMetricEvent(event);
        if (metricRepo.existsByEventId(event.eventId())) {
            log.warn("Métrica clínica duplicada descartada eventId={}", event.eventId());
            return false;
        }
        ClinicalMetricRecord record = new ClinicalMetricRecord();
        record.setEventId(event.eventId());
        record.setMetricType(event.metricType());
        record.setOccurredAt(event.occurredAt() != null ? event.occurredAt() : Instant.now());
        record.setAppointmentId(event.appointmentId());
        record.setServiceId(event.serviceId());
        record.setBoxId(event.boxId());
        record.setStatus(event.status());
        record.setRemainingSlots(event.remainingSlots());
        record.setDelta(event.delta());
        metricRepo.save(record);

        log.info("[ANALYTICS-METRIC] Registrada eventId={} tipo={} serviceId={} boxId={} delta={}",
                event.eventId(), event.metricType(), event.serviceId(), event.boxId(), event.delta());
        return true;
    }

    @Transactional(readOnly = true)
    public AnalyticsSummaryResponse getSummary() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (String status : TRACKED_STATUSES) {
            byStatus.put(status, appointmentRepo.countByCurrentStatus(status));
        }

        Map<String, Long> byMetricType = new LinkedHashMap<>();
        byMetricType.put("APPOINTMENT_REQUESTED_METRIC", metricRepo.countByMetricType("APPOINTMENT_REQUESTED_METRIC"));
        byMetricType.put("APPOINTMENT_STATUS_METRIC", metricRepo.countByMetricType("APPOINTMENT_STATUS_METRIC"));
        long boxReservations = metricRepo.countByMetricType("BOX_RESERVED");
        byMetricType.put("BOX_RESERVED", boxReservations);

        return new AnalyticsSummaryResponse(
                appointmentRepo.count(),
                metricRepo.count(),
                boxReservations,
                byStatus,
                byMetricType
        );
    }

    @Transactional(readOnly = true)
    public List<AppointmentAnalyticsRecord> listRecentAppointmentEvents() {
        return appointmentRepo.findTop20ByOrderByOccurredAtDesc();
    }

    @Transactional(readOnly = true)
    public List<ClinicalMetricRecord> listRecentMetrics() {
        return metricRepo.findTop20ByOrderByOccurredAtDesc();
    }

    private void validateAppointmentEvent(AppointmentStreamEvent event) {
        if (event == null || isBlank(event.eventId()) || isBlank(event.eventType())
                || event.appointmentId() == null || event.serviceId() == null || isBlank(event.currentStatus())) {
            throw new IllegalArgumentException("Payload de evento de cita inválido para analítica");
        }
    }

    private void validateMetricEvent(ClinicalMetricEvent event) {
        if (event == null || isBlank(event.eventId()) || isBlank(event.metricType())) {
            throw new IllegalArgumentException("Payload de métrica clínica inválido");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
