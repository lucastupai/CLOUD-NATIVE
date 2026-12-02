package cl.duoc.vidasalud.appointments.domain.event;

import cl.duoc.vidasalud.appointments.dto.AppointmentResponse;

/**
 * Evento de dominio emitido cuando se registra una nueva solicitud de atención.
 */
public record AppointmentCreatedEvent(AppointmentResponse appointment) {}
