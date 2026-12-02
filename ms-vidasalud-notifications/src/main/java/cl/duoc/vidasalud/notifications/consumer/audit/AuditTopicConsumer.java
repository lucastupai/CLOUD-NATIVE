package cl.duoc.vidasalud.notifications.consumer.audit;

import cl.duoc.vidasalud.notifications.config.RabbitTopologyProperties;
import cl.duoc.vidasalud.notifications.consumer.support.RabbitConsumerSupport;
import cl.duoc.vidasalud.notifications.consumer.support.RabbitPayloadParser;
import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Consumidor dedicado al tópico de auditoría (cmd.topic -> appointment.#).
 * Recibe eventos de ciclo de vida sin interferir ni duplicar las colas de comandos.
 */
@Component
public class AuditTopicConsumer {
    private static final Logger log = LoggerFactory.getLogger(AuditTopicConsumer.class);

    private final RabbitPayloadParser parser;
    private final RabbitConsumerSupport consumerSupport;
    private final RabbitTopologyProperties properties;

    public AuditTopicConsumer(RabbitPayloadParser parser,
                              RabbitConsumerSupport consumerSupport,
                              RabbitTopologyProperties properties) {
        this.parser = parser;
        this.consumerSupport = consumerSupport;
        this.properties = properties;
    }

    @RabbitListener(queues = "${vidasalud.rabbit.queues.audit}", ackMode = "MANUAL")
    public void onAuditEvent(Message message, Channel channel) throws IOException {
        consumerSupport.handle(
                message,
                channel,
                "AuditTopic",
                properties.queues().audit(),
                properties.routingKeys().auditDlq(),
                event -> log.info("[RABBIT-AUDIT] EventId={} Tipo={} RKey={} Payload={}",
                        parser.extractEventId(event),
                        event.path("type").asText("UNKNOWN"),
                        message.getMessageProperties().getReceivedRoutingKey(),
                        event.path("payload"))
        );
    }
}
