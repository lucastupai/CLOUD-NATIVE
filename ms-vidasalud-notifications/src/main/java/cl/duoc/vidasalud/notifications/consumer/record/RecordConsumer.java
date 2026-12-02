package cl.duoc.vidasalud.notifications.consumer.record;

import cl.duoc.vidasalud.notifications.config.RabbitTopologyProperties;
import cl.duoc.vidasalud.notifications.consumer.support.RabbitConsumerSupport;
import cl.duoc.vidasalud.notifications.consumer.support.RabbitPayloadParser;
import cl.duoc.vidasalud.notifications.service.RecordGenerationService;
import com.rabbitmq.client.Channel;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Consumidor del dominio funcional de Registros Clínicos y Generación de PDF.
 */
@Component
public class RecordConsumer {
    private final RecordGenerationService service;
    private final RabbitPayloadParser parser;
    private final RabbitConsumerSupport consumerSupport;
    private final RabbitTopologyProperties properties;

    public RecordConsumer(RecordGenerationService service,
                          RabbitPayloadParser parser,
                          RabbitConsumerSupport consumerSupport,
                          RabbitTopologyProperties properties) {
        this.service = service;
        this.parser = parser;
        this.consumerSupport = consumerSupport;
        this.properties = properties;
    }

    @RabbitListener(queues = "${vidasalud.rabbit.queues.record}", ackMode = "MANUAL")
    public void onRecordCommand(Message message, Channel channel) throws IOException {
        consumerSupport.handle(
                message,
                channel,
                "RegistroPDF",
                properties.queues().record(),
                properties.routingKeys().recordDlq(),
                event -> service.processRecordGeneration(parser.toRecordCommand(event))
        );
    }
}
