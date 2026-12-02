package cl.duoc.vidasalud.notifications.domain.command;

public record RecordGenerationCommand(
        String eventId,
        String eventType,
        long appointmentId,
        String patientName,
        String documentType
) {}
