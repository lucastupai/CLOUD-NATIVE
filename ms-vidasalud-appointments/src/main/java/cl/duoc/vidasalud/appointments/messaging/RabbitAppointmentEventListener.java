package cl.duoc.vidasalud.appointments.messaging;

import cl.duoc.vidasalud.appointments.application.messaging.AppointmentNotificationMapper;
import cl.duoc.vidasalud.appointments.application.messaging.NotificationCommand;
import cl.duoc.vidasalud.appointments.domain.event.AppointmentCreatedEvent;
import cl.duoc.vidasalud.appointments.domain.event.AppointmentStatusChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Adaptador de salida hacia RabbitMQ.
 * Escucha eventos de dominio tras el commit transaccional y envía cada comando
 * una única vez al exchange correspondiente, evitando duplicidades.
 */
@Component
@ConditionalOnProperty(name = "vidasalud.messaging.enabled", havingValue = "true", matchIfMissing = true)
public class RabbitAppointmentEventListener {
    private static final Logger log = LoggerFactory.getLogger(RabbitAppointmentEventListener.class);

    private final RabbitTemplate rabbitTemplate;
    private final AppointmentsMessagingProperties properties;
    private final AppointmentNotificationMapper mapper;

    public RabbitAppointmentEventListener(RabbitTemplate rabbitTemplate,
                                          AppointmentsMessagingProperties properties,
                                          AppointmentNotificationMapper mapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.properties = properties;
        this.mapper = mapper;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onAppointmentCreated(AppointmentCreatedEvent event) {
        mapper.fromCreation(event.appointment())
                .forEach(cmd -> dispatch(properties.directExchange(), cmd));
        dispatch(properties.topicExchange(),
                mapper.toAuditTopicEvent(event.appointment(), "APPOINTMENT_CREATED"));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onAppointmentStatusChanged(AppointmentStatusChangedEvent event) {
        mapper.fromStatusTransition(event.appointment(), event.newStatus())
                .forEach(cmd -> dispatch(properties.directExchange(), cmd));
        dispatch(properties.topicExchange(),
                mapper.toAuditTopicEvent(event.appointment(), "APPOINTMENT_STATUS_" + event.newStatus().name()));
    }

    private void dispatch(String exchange, NotificationCommand command) {
        EventEnvelope<?> envelope = EventEnvelope.of(command.eventType(), command.payload(), command.correlationId());
        try {
            rabbitTemplate.convertAndSend(exchange, command.routingKey(), envelope, msg -> {
                msg.getMessageProperties().setMessageId(envelope.eventId());
                msg.getMessageProperties().setCorrelationId(envelope.correlationId());
                msg.getMessageProperties().setContentType("application/json");
                msg.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                msg.getMessageProperties().setHeader("X-Trace-Id", envelope.traceId());
                msg.getMessageProperties().setHeader("X-Event-Type", envelope.type());
                return msg;
            });
            log.info("RabbitMQ enviado exchange='{}' rkey='{}' eventId='{}' tipo='{}'",
                    exchange, command.routingKey(), envelope.eventId(), envelope.type());
        } catch (Exception ex) {
            log.error("Error al publicar mensaje en RabbitMQ exchange='{}' rkey='{}': {}",
                    exchange, command.routingKey(), ex.getMessage(), ex);
        }
    }
}
