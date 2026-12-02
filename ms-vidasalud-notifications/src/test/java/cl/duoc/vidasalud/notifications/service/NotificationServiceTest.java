package cl.duoc.vidasalud.notifications.service;

import cl.duoc.vidasalud.notifications.consumer.support.RabbitPayloadParser;
import cl.duoc.vidasalud.notifications.domain.command.AdmissionTicketCommand;
import cl.duoc.vidasalud.notifications.domain.command.EmailNotificationCommand;
import cl.duoc.vidasalud.notifications.domain.command.RecordGenerationCommand;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotificationServiceTest {
    private final EmailNotificationService emailService = new EmailNotificationService();
    private final AdmissionTicketService admissionService = new AdmissionTicketService();
    private final RecordGenerationService recordService = new RecordGenerationService();
    private final RabbitPayloadParser parser = new RabbitPayloadParser(new ObjectMapper());
    private final IdempotencyGuard idempotencyGuard = new IdempotencyGuard();

    @Test
    void processesEmailNotificationSuccessfully() {
        EmailNotificationCommand cmd = new EmailNotificationCommand(
                "evt-001", "APPOINTMENT_CONFIRMED", 1001L,
                "paciente@vidasalud.cl", "Cita confirmada", "Mensaje"
        );
        assertThatCode(() -> emailService.processEmail(cmd)).doesNotThrowAnyException();
    }

    @Test
    void processesAdmissionTicketSuccessfully() {
        AdmissionTicketCommand cmd = new AdmissionTicketCommand(
                "evt-002", "ADMISSION_TICKET_GENERATED", 1002L, 5L, "Juan Perez", "BOX_RESERVATION"
        );
        assertThatCode(() -> admissionService.processAdmissionTicket(cmd)).doesNotThrowAnyException();
    }

    @Test
    void processesRecordGenerationSuccessfully() {
        RecordGenerationCommand cmd = new RecordGenerationCommand(
                "evt-003", "GENERATE_RECORD_PDF", 1003L, "Maria Lopez", "RESUMEN_CLINICO"
        );
        String docId = recordService.processRecordGeneration(cmd);
        assertThat(docId).startsWith("DOC-");
    }

    @Test
    void parserRejectsSimulatedFailureForDlq() {
        String json = """
                {
                    "eventId": "evt-999",
                    "simulateFailure": true,
                    "payload": { "appointmentId": 999 }
                }
                """;
        assertThatThrownBy(() -> parser.parseAndValidate(json.getBytes(StandardCharsets.UTF_8), "Email"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("DLQ");
    }

    @Test
    void deduplicatesRepeatedEventIds() {
        assertThat(idempotencyGuard.tryAcquire("Email", "evt-dup-1")).isTrue();
        assertThat(idempotencyGuard.tryAcquire("Email", "evt-dup-1")).isFalse();
        assertThat(idempotencyGuard.tryAcquire("Admisión", "evt-dup-1")).isTrue();
    }
}
