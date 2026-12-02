package cl.duoc.vidasalud.notifications.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Servicio de dominio para bitácora de auditoría clínica.
 */
@Service
public class AuditTrailService {
    private static final Logger log = LoggerFactory.getLogger(AuditTrailService.class);

    public void recordAuditEvent(String eventId, String eventType, Long appointmentId, String currentStatus) {
        if (eventId == null || eventId.isBlank() || appointmentId == null) {
            throw new IllegalArgumentException("Evento de auditoría inválido: faltan identificadores requeridos");
        }
        log.info("[KAFKA-AUDIT-TRAIL] EventId={} | Tipo={} | Cita=#{} | EstadoActual={}",
                eventId, eventType, appointmentId, currentStatus);
    }
}
