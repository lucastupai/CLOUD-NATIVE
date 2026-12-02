package cl.duoc.vidasalud.appointments.application.messaging;

import cl.duoc.vidasalud.appointments.domain.AppointmentStatus;
import cl.duoc.vidasalud.appointments.dto.AppointmentResponse;
import cl.duoc.vidasalud.appointments.messaging.AppointmentsMessagingProperties;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Traduce eventos de dominio del ciclo de vida de citas en comandos funcionales
 * independientes del transporte de mensajería.
 */
@Component
public class AppointmentNotificationMapper {

    private final AppointmentsMessagingProperties properties;

    public AppointmentNotificationMapper(AppointmentsMessagingProperties properties) {
        this.properties = properties;
    }

    public List<NotificationCommand> fromCreation(AppointmentResponse appointment) {
        String correlationId = correlationId(appointment);
        return List.of(new NotificationCommand(
                properties.emailRoutingKey(),
                "APPOINTMENT_REQUESTED",
                correlationId,
                Map.of(
                        "appointmentId", appointment.id(),
                        "patientId", safeString(appointment.patientId()),
                        "patientName", appointment.patientName(),
                        "patientEmail", appointment.patientEmail(),
                        "serviceId", appointment.serviceId(),
                        "status", appointment.status().name(),
                        "scheduledAt", appointment.scheduledAt().toString(),
                        "notificationSubject", "Solicitud de atención médica recibida",
                        "notificationMessage", "Estimado(a) " + appointment.patientName()
                                + ", su solicitud para la prestación #" + appointment.serviceId()
                                + " ha sido recibida y se encuentra SOLICITADA."
                )
        ));
    }

    public List<NotificationCommand> fromStatusTransition(AppointmentResponse appointment, AppointmentStatus target) {
        String correlationId = correlationId(appointment);
        long boxId = appointment.boxId() != null ? appointment.boxId() : 0L;

        return switch (target) {
            case CONFIRMADA -> List.of(
                    new NotificationCommand(
                            properties.emailRoutingKey(),
                            "APPOINTMENT_CONFIRMED",
                            correlationId,
                            Map.of(
                                    "appointmentId", appointment.id(),
                                    "patientName", appointment.patientName(),
                                    "patientEmail", appointment.patientEmail(),
                                    "boxId", boxId,
                                    "scheduledAt", appointment.scheduledAt().toString(),
                                    "notificationSubject", "Confirmación de cita médica - VidaSalud",
                                    "notificationMessage", "Su cita ha sido confirmada en el Box #" + boxId + "."
                            )
                    ),
                    new NotificationCommand(
                            properties.admissionRoutingKey(),
                            "ADMISSION_TICKET_GENERATED",
                            correlationId,
                            Map.of(
                                    "appointmentId", appointment.id(),
                                    "boxId", boxId,
                                    "patientName", appointment.patientName(),
                                    "serviceId", appointment.serviceId(),
                                    "ticketType", "BOX_RESERVATION",
                                    "scheduledAt", appointment.scheduledAt().toString()
                            )
                    )
            );
            case EN_ESPERA -> List.of(
                    new NotificationCommand(
                            properties.admissionRoutingKey(),
                            "PATIENT_WAITING",
                            correlationId,
                            Map.of(
                                    "appointmentId", appointment.id(),
                                    "boxId", boxId,
                                    "patientName", appointment.patientName(),
                                    "status", AppointmentStatus.EN_ESPERA.name(),
                                    "ticketType", "WAITING_ROOM"
                            )
                    )
            );
            case EN_ATENCION -> List.of(
                    new NotificationCommand(
                            properties.admissionRoutingKey(),
                            "CALL_TO_BOX",
                            correlationId,
                            Map.of(
                                    "appointmentId", appointment.id(),
                                    "boxId", boxId,
                                    "patientName", appointment.patientName(),
                                    "action", "LLAMAR_A_BOX"
                            )
                    ),
                    new NotificationCommand(
                            properties.emailRoutingKey(),
                            "CALL_NOTIFICATION",
                            correlationId,
                            Map.of(
                                    "appointmentId", appointment.id(),
                                    "patientEmail", appointment.patientEmail(),
                                    "patientName", appointment.patientName(),
                                    "notificationSubject", "Llamado a Box Clínico - VidaSalud",
                                    "notificationMessage", "Por favor acérquese de inmediato al Box #" + boxId + "."
                            )
                    )
            );
            case CERRADA -> List.of(
                    new NotificationCommand(
                            properties.recordRoutingKey(),
                            "GENERATE_RECORD_PDF",
                            correlationId,
                            Map.of(
                                    "appointmentId", appointment.id(),
                                    "patientName", appointment.patientName(),
                                    "serviceId", appointment.serviceId(),
                                    "boxId", boxId,
                                    "documentType", "RESUMEN_DE_ATENCION_CLINICA"
                            )
                    ),
                    new NotificationCommand(
                            properties.emailRoutingKey(),
                            "APPOINTMENT_CLOSED",
                            correlationId,
                            Map.of(
                                    "appointmentId", appointment.id(),
                                    "patientEmail", appointment.patientEmail(),
                                    "patientName", appointment.patientName(),
                                    "notificationSubject", "Comprobante de atención finalizada - VidaSalud",
                                    "notificationMessage", "Su atención médica ha sido completada. Se ha generado su resumen de atención."
                            )
                    )
            );
            case CANCELADA -> List.of(
                    new NotificationCommand(
                            properties.emailRoutingKey(),
                            "APPOINTMENT_CANCELLED",
                            correlationId,
                            Map.of(
                                    "appointmentId", appointment.id(),
                                    "patientEmail", appointment.patientEmail(),
                                    "patientName", appointment.patientName(),
                                    "notificationSubject", "Cancelación de atención médica - VidaSalud",
                                    "notificationMessage", "Su atención médica #" + appointment.id() + " ha sido CANCELADA."
                            )
                    )
            );
            case SOLICITADA -> List.of();
        };
    }

    public NotificationCommand toAuditTopicEvent(AppointmentResponse appointment, String eventType) {
        return new NotificationCommand(
                "appointment." + appointment.status().name().toLowerCase(),
                eventType,
                correlationId(appointment),
                Map.of(
                        "appointmentId", appointment.id(),
                        "patientId", safeString(appointment.patientId()),
                        "serviceId", appointment.serviceId(),
                        "boxId", appointment.boxId() != null ? appointment.boxId() : 0L,
                        "status", appointment.status().name(),
                        "scheduledAt", appointment.scheduledAt().toString()
                )
        );
    }

    private String correlationId(AppointmentResponse appointment) {
        return "app-" + appointment.id();
    }

    private String safeString(String value) {
        return value != null ? value : "";
    }
}
