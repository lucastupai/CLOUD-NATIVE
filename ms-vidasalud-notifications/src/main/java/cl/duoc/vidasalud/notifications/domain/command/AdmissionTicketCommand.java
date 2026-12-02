package cl.duoc.vidasalud.notifications.domain.command;

public record AdmissionTicketCommand(
        String eventId,
        String eventType,
        long appointmentId,
        long boxId,
        String patientName,
        String ticketType
) {}
