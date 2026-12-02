package cl.duoc.vidasalud.appointments.application.messaging;

import java.util.Map;

/**
 * Comando lógico desacoplado del transporte para despachar notificaciones o tareas asíncronas.
 */
public record NotificationCommand(
        String routingKey,
        String eventType,
        String correlationId,
        Map<String, Object> payload
) {}
