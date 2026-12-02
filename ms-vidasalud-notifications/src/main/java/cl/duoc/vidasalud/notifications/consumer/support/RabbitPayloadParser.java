package cl.duoc.vidasalud.notifications.consumer.support;

import cl.duoc.vidasalud.notifications.domain.command.AdmissionTicketCommand;
import cl.duoc.vidasalud.notifications.domain.command.EmailNotificationCommand;
import cl.duoc.vidasalud.notifications.domain.command.RecordGenerationCommand;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Traduce los mensajes JSON recibidos desde RabbitMQ en comandos de dominio tipados,
 * manteniendo el parsing y la simulación de fallos DLQ fuera de la capa de negocio.
 */
@Component
public class RabbitPayloadParser {
    private final ObjectMapper objectMapper;

    public RabbitPayloadParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public JsonNode parseAndValidate(byte[] body, String flowName) throws IOException {
        JsonNode event = objectMapper.readTree(body);
        if (event == null || !event.isObject()) {
            throw new IllegalArgumentException("Payload de evento inválido o nulo en flujo " + flowName);
        }
        if (event.path("simulateFailure").asBoolean(false)
                || event.path("payload").path("simulateFailure").asBoolean(false)) {
            throw new IllegalArgumentException("Simulación de fallo para prueba de DLQ en flujo de " + flowName);
        }
        return event;
    }

    public String extractEventId(JsonNode event) {
        return event.path("eventId").asText("N/A");
    }

    public EmailNotificationCommand toEmailCommand(JsonNode event) {
        JsonNode payload = unwrapPayload(event);
        return new EmailNotificationCommand(
                extractEventId(event),
                event.path("type").asText(event.path("eventType").asText("EMAIL_DISPATCH")),
                resolveAppointmentId(event, payload),
                payload.path("patientEmail").asText(payload.path("email").asText("sin-email@vidasalud.cl")),
                payload.path("notificationSubject").asText("Notificación VidaSalud"),
                payload.path("notificationMessage").asText("")
        );
    }

    public AdmissionTicketCommand toAdmissionCommand(JsonNode event) {
        JsonNode payload = unwrapPayload(event);
        return new AdmissionTicketCommand(
                extractEventId(event),
                event.path("type").asText(event.path("eventType").asText("ADMISSION_ACTION")),
                resolveAppointmentId(event, payload),
                payload.path("boxId").asLong(0),
                payload.path("patientName").asText("Paciente"),
                payload.path("ticketType").asText("TICKET_CLINICO")
        );
    }

    public RecordGenerationCommand toRecordCommand(JsonNode event) {
        JsonNode payload = unwrapPayload(event);
        return new RecordGenerationCommand(
                extractEventId(event),
                event.path("type").asText(event.path("eventType").asText("RECORD_GEN")),
                resolveAppointmentId(event, payload),
                payload.path("patientName").asText("Paciente"),
                payload.path("documentType").asText("COMPROBANTE_RESUMEN_ATENCION")
        );
    }

    private JsonNode unwrapPayload(JsonNode event) {
        if (event.has("payload") && event.get("payload").isObject()) {
            return event.get("payload");
        }
        if (event.has("appointment") && event.get("appointment").isObject()) {
            return event.get("appointment");
        }
        return event;
    }

    private long resolveAppointmentId(JsonNode event, JsonNode payload) {
        long id = payload.path("appointmentId").asLong(0);
        if (id > 0) {
            return id;
        }
        id = payload.path("id").asLong(0);
        if (id > 0) {
            return id;
        }
        return event.path("appointment").path("id").asLong(0);
    }
}
