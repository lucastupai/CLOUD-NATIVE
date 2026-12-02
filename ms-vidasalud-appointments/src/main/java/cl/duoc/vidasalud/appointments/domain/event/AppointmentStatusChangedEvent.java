package cl.duoc.vidasalud.appointments.domain.event;

import cl.duoc.vidasalud.appointments.domain.AppointmentStatus;
import cl.duoc.vidasalud.appointments.dto.AppointmentResponse;

/**
 * Evento de dominio emitido cuando una atención médica transiciona de estado.
 */
public record AppointmentStatusChangedEvent(
        AppointmentResponse appointment,
        AppointmentStatus previousStatus,
        AppointmentStatus newStatus
) {}
