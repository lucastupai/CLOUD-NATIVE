package cl.duoc.vidasalud.catalog.domain.event;

import cl.duoc.vidasalud.catalog.dto.BoxResponse;

/**
 * Evento de dominio emitido cuando se reserva un cupo de box clínico.
 */
public record BoxReservedEvent(BoxResponse box) {}
