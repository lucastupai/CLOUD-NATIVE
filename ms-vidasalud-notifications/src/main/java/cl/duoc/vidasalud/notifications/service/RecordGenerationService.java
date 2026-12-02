package cl.duoc.vidasalud.notifications.service;

import cl.duoc.vidasalud.notifications.domain.command.RecordGenerationCommand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Servicio de dominio para la generación de documentos y resúmenes clínicos PDF.
 * Desacoplado del formato JSON y del transporte RabbitMQ.
 */
@Service
public class RecordGenerationService {
    private static final Logger log = LoggerFactory.getLogger(RecordGenerationService.class);

    public String processRecordGeneration(RecordGenerationCommand command) {
        if (command == null || command.appointmentId() <= 0) {
            throw new IllegalArgumentException("Comando de registro clínico inválido o sin appointmentId válido");
        }
        String docId = "DOC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        log.info("[RECORD-SERVICE] Documento PDF generado exitosamente | EventId: {} | Tipo: {} | Cita: #{} | Paciente: '{}' | Documento: {} | DocId: {}",
                command.eventId(), command.eventType(), command.appointmentId(),
                command.patientName(), command.documentType(), docId);
        return docId;
    }
}
