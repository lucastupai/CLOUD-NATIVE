package cl.duoc.vidasalud.notifications.consumer.email;

import cl.duoc.vidasalud.notifications.config.RabbitTopologyProperties;
import cl.duoc.vidasalud.notifications.consumer.support.RabbitConsumerSupport;
import cl.duoc.vidasalud.notifications.consumer.support.RabbitPayloadParser;
import cl.duoc.vidasalud.notifications.service.EmailNotificationService;
import com.rabbitmq.client.Channel;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Consumidor del dominio funcional de Email / Notificaciones al paciente.
 */
@Component
public class EmailConsumer {
    private final EmailNotificationService service;
    private final RabbitPayloadParser parser;
    private final RabbitConsumerSupport consumerSupport;
    private final RabbitTopologyProperties properties;

    public EmailConsumer(EmailNotificationService service,
                         RabbitPayloadParser parser,
                         RabbitConsumerSupport consumerSupport,
                         RabbitTopologyProperties properties) {
        this.service = service;
        this.parser = parser;
        this.consumerSupport = consumerSupport;
        this.properties = properties;
    }

    @RabbitListener(queues = "${vidasalud.rabbit.queues.email}", ackMode = "MANUAL")
    public void onEmailCommand(Message message, Channel channel) throws IOException {
        consumerSupport.handle(
                message,
                channel,
                "Email",
                properties.queues().email(),
                properties.routingKeys().emailDlq(),
                event -> service.processEmail(parser.toEmailCommand(event))
        );
    }
}
