package cl.duoc.vidasalud.appointments.messaging.kafka;

import cl.duoc.vidasalud.appointments.domain.AppointmentStatus;
import cl.duoc.vidasalud.appointments.domain.event.AppointmentCreatedEvent;
import cl.duoc.vidasalud.appointments.dto.AppointmentResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KafkaAppointmentEventListenerTest {

    @Mock
    KafkaTemplate<String, Object> kafkaTemplate;

    @Test
    void publishesToBothConfiguredKafkaTopicsOnCreation() {
        when(kafkaTemplate.send(any(), any(), any())).thenReturn(new CompletableFuture<>());
        AppointmentsKafkaProperties props = new AppointmentsKafkaProperties(
                true,
                new AppointmentsKafkaProperties.Topics("vidasalud.appointments.events", "vidasalud.analytics.metrics"),
                new AppointmentsKafkaProperties.TopicDefaults(3, (short) 3, 2, "604800000", "2592000000", "delete")
        );
        KafkaAppointmentEventListener listener = new KafkaAppointmentEventListener(kafkaTemplate, props);
        AppointmentResponse response = new AppointmentResponse(
                77L, "pat-77", "Ana Soto", "ana@vidasalud.cl",
                2L, null, OffsetDateTime.now().plusDays(1), AppointmentStatus.SOLICITADA,
                Instant.now(), Instant.now()
        );

        listener.onAppointmentCreated(new AppointmentCreatedEvent(response));

        verify(kafkaTemplate).send(eq("vidasalud.appointments.events"), eq("77"), any(AppointmentStreamEvent.class));
        verify(kafkaTemplate).send(eq("vidasalud.analytics.metrics"), eq("service-2"), any(ClinicalMetricEvent.class));
    }
}
