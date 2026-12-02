package cl.duoc.vidasalud.notifications.service;

import cl.duoc.vidasalud.notifications.domain.command.AdmissionTicketCommand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Servicio de dominio para la emisión de tickets de admisión y llamado a box clínico.
 * Desacoplado del formato JSON y del transporte RabbitMQ.
 */
@Service
public class AdmissionTicketService {
    private static final Logger log = LoggerFactory.getLogger(AdmissionTicketService.class);

    public void processAdmissionTicket(AdmissionTicketCommand command) {
        if (command == null || command.appointmentId() <= 0) {
            throw new IllegalArgumentException("Comando de admisión inválido o sin appointmentId válido");
        }
        log.info("[ADMISSION-SERVICE] Ticket emitido para Box | EventId: {} | Tipo: {} | Cita: #{} | Paciente: '{}' | Box Asignado: #{} | Ticket: '{}'",
                command.eventId(), command.eventType(), command.appointmentId(),
                command.patientName(), command.boxId(), command.ticketType());
    }
}
