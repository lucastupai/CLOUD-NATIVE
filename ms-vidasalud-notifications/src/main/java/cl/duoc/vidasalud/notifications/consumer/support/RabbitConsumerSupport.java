package cl.duoc.vidasalud.notifications.consumer.support;

import cl.duoc.vidasalud.notifications.service.DlqManualManagementService;
import cl.duoc.vidasalud.notifications.service.IdempotencyGuard;
import com.fasterxml.jackson.databind.JsonNode;
import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.function.Consumer;

/**
 * Infraestructura compartida para consumidores RabbitMQ:
 * encapsula parsing, verificación de idempotencia, ACK explícito y envío a DLQ ante errores.
 */
@Component
public class RabbitConsumerSupport {
    private static final Logger log = LoggerFactory.getLogger(RabbitConsumerSupport.class);

    private final RabbitPayloadParser parser;
    private final IdempotencyGuard idempotencyGuard;
    private final DlqManualManagementService dlqService;

    public RabbitConsumerSupport(RabbitPayloadParser parser,
                                 IdempotencyGuard idempotencyGuard,
                                 DlqManualManagementService dlqService) {
        this.parser = parser;
        this.idempotencyGuard = idempotencyGuard;
        this.dlqService = dlqService;
    }

    public void handle(Message message,
                       Channel channel,
                       String flowName,
                       String sourceQueue,
                       String dlqRoutingKey,
                       Consumer<JsonNode> handler) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        try {
            JsonNode event = parser.parseAndValidate(message.getBody(), flowName);
            String eventId = parser.extractEventId(event);

            if (!idempotencyGuard.tryAcquire(flowName, eventId)) {
                log.warn("Evento duplicado descartado en flujo={} eventId={} tag={}", flowName, eventId, deliveryTag);
                channel.basicAck(deliveryTag, false);
                return;
            }

            handler.accept(event);
            channel.basicAck(deliveryTag, false);
            log.debug("ACK explícito emitido flujo={} eventId={} tag={}", flowName, eventId, deliveryTag);
        } catch (Exception ex) {
            log.error("Fallo al procesar flujo={} [tag={}]: {}", flowName, deliveryTag, ex.getMessage());
            dlqService.forwardToDlq(message, channel, sourceQueue, dlqRoutingKey, ex);
        }
    }
}
