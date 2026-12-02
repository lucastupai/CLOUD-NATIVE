package cl.duoc.vidasalud.analytics.messaging.kafka;

import cl.duoc.vidasalud.analytics.dto.AppointmentStreamEvent;
import cl.duoc.vidasalud.analytics.service.ClinicalAnalyticsService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AppointmentStreamConsumerTest {
    @Mock ClinicalAnalyticsService analyticsService;
    @InjectMocks AppointmentStreamConsumer consumer;

    @Test
    void delegatesValidRecordToAnalyticsService() {
        AppointmentStreamEvent event = new AppointmentStreamEvent(
                "evt-1", "APPOINTMENT_CREATED", Instant.now(),
                15L, "pat-15", "Camila", 2L, null, null, "SOLICITADA", OffsetDateTime.now()
        );
        ConsumerRecord<String, AppointmentStreamEvent> record =
                new ConsumerRecord<>("vidasalud.appointments.events", 0, 1L, "15", event);

        consumer.onAppointmentEvent(record);

        verify(analyticsService).recordAppointmentEvent(event);
    }

    @Test
    void throwsOnSimulatedFailureForDltRouting() {
        AppointmentStreamEvent event = new AppointmentStreamEvent(
                "evt-err", "SIMULATE_FAILURE", Instant.now(),
                15L, "pat-15", "Camila", 2L, null, null, "SOLICITADA", OffsetDateTime.now()
        );
        ConsumerRecord<String, AppointmentStreamEvent> record =
                new ConsumerRecord<>("vidasalud.appointments.events", 0, 2L, "15", event);

        assertThatThrownBy(() -> consumer.onAppointmentEvent(record))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("DLT");
    }
}
