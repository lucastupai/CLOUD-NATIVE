package cl.duoc.vidasalud.notifications.domain.command;

public record EmailNotificationCommand(
        String eventId,
        String eventType,
        long appointmentId,
        String recipientEmail,
        String subject,
        String message
) {}
