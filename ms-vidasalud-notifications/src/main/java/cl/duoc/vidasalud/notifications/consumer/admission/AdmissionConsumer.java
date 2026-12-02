package cl.duoc.vidasalud.notifications.consumer.admission;

import cl.duoc.vidasalud.notifications.config.RabbitTopologyProperties;
import cl.duoc.vidasalud.notifications.consumer.support.RabbitConsumerSupport;
import cl.duoc.vidasalud.notifications.consumer.support.RabbitPayloadParser;
import cl.duoc.vidasalud.notifications.service.AdmissionTicketService;
import com.rabbitmq.client.Channel;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Consumidor del dominio funcional de Admisión y Tickets de Box Clínico.
 */
@Component
public class AdmissionConsumer {
    private final AdmissionTicketService service;
    private final RabbitPayloadParser parser;
    private final RabbitConsumerSupport consumerSupport;
    private final RabbitTopologyProperties properties;

    public AdmissionConsumer(AdmissionTicketService service,
                             RabbitPayloadParser parser,
                             RabbitConsumerSupport consumerSupport,
                             RabbitTopologyProperties properties) {
        this.service = service;
        this.parser = parser;
        this.consumerSupport = consumerSupport;
        this.properties = properties;
    }

    @RabbitListener(queues = "${vidasalud.rabbit.queues.admission}", ackMode = "MANUAL")
    public void onAdmissionCommand(Message message, Channel channel) throws IOException {
        consumerSupport.handle(
                message,
                channel,
                "Admisión",
                properties.queues().admission(),
                properties.routingKeys().admissionDlq(),
                event -> service.processAdmissionTicket(parser.toAdmissionCommand(event))
        );
    }
}
