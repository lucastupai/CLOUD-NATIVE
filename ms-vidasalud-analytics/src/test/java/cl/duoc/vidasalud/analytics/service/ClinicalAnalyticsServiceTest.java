package cl.duoc.vidasalud.analytics.service;

import cl.duoc.vidasalud.analytics.domain.AppointmentAnalyticsRecord;
import cl.duoc.vidasalud.analytics.domain.ClinicalMetricRecord;
import cl.duoc.vidasalud.analytics.dto.AppointmentStreamEvent;
import cl.duoc.vidasalud.analytics.dto.ClinicalMetricEvent;
import cl.duoc.vidasalud.analytics.repository.AppointmentAnalyticsRepository;
import cl.duoc.vidasalud.analytics.repository.ClinicalMetricRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClinicalAnalyticsServiceTest {
    @Mock AppointmentAnalyticsRepository appointmentRepo;
    @Mock ClinicalMetricRepository metricRepo;
    @InjectMocks ClinicalAnalyticsService service;

    @Test
    void recordsNewAppointmentEventAndSkipsDuplicates() {
        AppointmentStreamEvent event = new AppointmentStreamEvent(
                "evt-kafka-1", "APPOINTMENT_CREATED", Instant.now(),
                10L, "pat-1", "Paciente", 1L, null, null, "SOLICITADA", OffsetDateTime.now()
        );
        when(appointmentRepo.existsByEventId("evt-kafka-1")).thenReturn(false).thenReturn(true);

        assertThat(service.recordAppointmentEvent(event)).isTrue();
        assertThat(service.recordAppointmentEvent(event)).isFalse();

        verify(appointmentRepo).save(any(AppointmentAnalyticsRecord.class));
    }

    @Test
    void recordsMetricEventSuccessfully() {
        ClinicalMetricEvent metric = new ClinicalMetricEvent(
                "met-1", "BOX_RESERVED", Instant.now(), null, 1L, 3L, "RESERVED", 7, 1
        );
        when(metricRepo.existsByEventId("met-1")).thenReturn(false);

        assertThat(service.recordMetricEvent(metric)).isTrue();
        verify(metricRepo).save(any(ClinicalMetricRecord.class));
    }

    @Test
    void rejectsInvalidAppointmentPayload() {
        AppointmentStreamEvent invalid = new AppointmentStreamEvent(
                "", "APPOINTMENT_CREATED", Instant.now(),
                null, "pat-1", "Paciente", 1L, null, null, "SOLICITADA", OffsetDateTime.now()
        );
        assertThatThrownBy(() -> service.recordAppointmentEvent(invalid))
                .isInstanceOf(IllegalArgumentException.class);
        verify(appointmentRepo, never()).save(any());
    }
}
