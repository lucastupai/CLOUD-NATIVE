package cl.duoc.vidasalud.appointments.application.messaging;

import cl.duoc.vidasalud.appointments.domain.AppointmentStatus;
import cl.duoc.vidasalud.appointments.dto.AppointmentResponse;
import cl.duoc.vidasalud.appointments.messaging.AppointmentsMessagingProperties;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AppointmentNotificationMapperTest {

    private final AppointmentNotificationMapper mapper = new AppointmentNotificationMapper(
            new AppointmentsMessagingProperties(
                    true, "cmd.direct", "cmd.topic", "email.send", "admission.ticket", "record.gen"
            )
    );

    @Test
    void createsSingleEmailCommandWithoutDuplicatesOnCreation() {
        AppointmentResponse response = sampleResponse(AppointmentStatus.SOLICITADA, null);

        List<NotificationCommand> commands = mapper.fromCreation(response);

        assertThat(commands).hasSize(1);
        assertThat(commands.get(0).routingKey()).isEqualTo("email.send");
        assertThat(commands.get(0).eventType()).isEqualTo("APPOINTMENT_REQUESTED");
    }

    @Test
    void mapsConfirmedTransitionToOneEmailAndOneAdmissionCommand() {
        AppointmentResponse response = sampleResponse(AppointmentStatus.CONFIRMADA, 5L);

        List<NotificationCommand> commands = mapper.fromStatusTransition(response, AppointmentStatus.CONFIRMADA);

        assertThat(commands).hasSize(2);
        assertThat(commands).extracting(NotificationCommand::routingKey)
                .containsExactly("email.send", "admission.ticket");
    }

    private AppointmentResponse sampleResponse(AppointmentStatus status, Long boxId) {
        return new AppointmentResponse(
                10L, "pat-1", "Paciente Prueba", "prueba@vidasalud.cl",
                1L, boxId, OffsetDateTime.now().plusDays(1), status, Instant.now(), Instant.now()
        );
    }
}
