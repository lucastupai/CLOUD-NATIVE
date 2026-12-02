package cl.duoc.vidasalud.notifications.service;

import cl.duoc.vidasalud.notifications.domain.command.EmailNotificationCommand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Servicio de dominio para el despacho de notificaciones por correo/push al paciente.
 * Desacoplado del formato JSON y del transporte RabbitMQ.
 */
@Service
public class EmailNotificationService {
    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);

    public void processEmail(EmailNotificationCommand command) {
        if (command == null || command.recipientEmail() == null || command.recipientEmail().isBlank()) {
            throw new IllegalArgumentException("Comando de correo inválido o sin destinatario");
        }
        log.info("[EMAIL-SERVICE] Notificación procesada con éxito | EventId: {} | Tipo: {} | Cita: #{} | Destinatario: {} | Asunto: '{}'",
                command.eventId(), command.eventType(), command.appointmentId(),
                command.recipientEmail(), command.subject());
    }
}
