package cl.duoc.vidasalud.notifications.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración centralizada de RabbitMQ:
 * - Exchanges: cmd.direct (comandos puntuales), cmd.topic (auditoría por patrones), cmd.dead.dlx (DLQ).
 * - Colas principales con x-dead-letter-exchange y x-dead-letter-routing-key configurados.
 * - Bindings separados por flujo sin duplicar entregas entre cmd.direct y cmd.topic.
 */
@Configuration
@EnableConfigurationProperties(RabbitTopologyProperties.class)
public class RabbitConfig {

    @Bean
    public DirectExchange cmdDirectExchange(RabbitTopologyProperties props) {
        return new DirectExchange(props.exchanges().direct(), true, false);
    }

    @Bean
    public TopicExchange cmdTopicExchange(RabbitTopologyProperties props) {
        return new TopicExchange(props.exchanges().topic(), true, false);
    }

    @Bean
    public DirectExchange deadLetterExchange(RabbitTopologyProperties props) {
        return new DirectExchange(props.exchanges().dlx(), true, false);
    }

    @Bean
    public Queue emailQueue(RabbitTopologyProperties props) {
        return durableWithDlx(props.queues().email(), props.exchanges().dlx(), props.routingKeys().emailDlq());
    }

    @Bean
    public Queue emailDlq(RabbitTopologyProperties props) {
        return QueueBuilder.durable(props.queues().emailDlq()).build();
    }

    @Bean
    public Queue admissionQueue(RabbitTopologyProperties props) {
        return durableWithDlx(props.queues().admission(), props.exchanges().dlx(), props.routingKeys().admissionDlq());
    }

    @Bean
    public Queue admissionDlq(RabbitTopologyProperties props) {
        return QueueBuilder.durable(props.queues().admissionDlq()).build();
    }

    @Bean
    public Queue recordQueue(RabbitTopologyProperties props) {
        return durableWithDlx(props.queues().record(), props.exchanges().dlx(), props.routingKeys().recordDlq());
    }

    @Bean
    public Queue recordDlq(RabbitTopologyProperties props) {
        return QueueBuilder.durable(props.queues().recordDlq()).build();
    }

    @Bean
    public Queue auditQueue(RabbitTopologyProperties props) {
        return durableWithDlx(props.queues().audit(), props.exchanges().dlx(), props.routingKeys().auditDlq());
    }

    @Bean
    public Queue auditDlq(RabbitTopologyProperties props) {
        return QueueBuilder.durable(props.queues().auditDlq()).build();
    }

    @Bean
    public Binding emailDirectBinding(Queue emailQueue, DirectExchange cmdDirectExchange, RabbitTopologyProperties props) {
        return BindingBuilder.bind(emailQueue).to(cmdDirectExchange).with(props.routingKeys().emailDirect());
    }

    @Bean
    public Binding emailDeadLetterBinding(Queue emailDlq, DirectExchange deadLetterExchange, RabbitTopologyProperties props) {
        return BindingBuilder.bind(emailDlq).to(deadLetterExchange).with(props.routingKeys().emailDlq());
    }

    @Bean
    public Binding admissionDirectBinding(Queue admissionQueue, DirectExchange cmdDirectExchange, RabbitTopologyProperties props) {
        return BindingBuilder.bind(admissionQueue).to(cmdDirectExchange).with(props.routingKeys().admissionDirect());
    }

    @Bean
    public Binding admissionDeadLetterBinding(Queue admissionDlq, DirectExchange deadLetterExchange, RabbitTopologyProperties props) {
        return BindingBuilder.bind(admissionDlq).to(deadLetterExchange).with(props.routingKeys().admissionDlq());
    }

    @Bean
    public Binding recordDirectBinding(Queue recordQueue, DirectExchange cmdDirectExchange, RabbitTopologyProperties props) {
        return BindingBuilder.bind(recordQueue).to(cmdDirectExchange).with(props.routingKeys().recordDirect());
    }

    @Bean
    public Binding recordDeadLetterBinding(Queue recordDlq, DirectExchange deadLetterExchange, RabbitTopologyProperties props) {
        return BindingBuilder.bind(recordDlq).to(deadLetterExchange).with(props.routingKeys().recordDlq());
    }

    @Bean
    public Binding auditTopicBinding(Queue auditQueue, TopicExchange cmdTopicExchange, RabbitTopologyProperties props) {
        return BindingBuilder.bind(auditQueue).to(cmdTopicExchange).with(props.routingKeys().auditTopic());
    }

    @Bean
    public Binding auditDeadLetterBinding(Queue auditDlq, DirectExchange deadLetterExchange, RabbitTopologyProperties props) {
        return BindingBuilder.bind(auditDlq).to(deadLetterExchange).with(props.routingKeys().auditDlq());
    }

    @Bean
    public Jackson2JsonMessageConverter rabbitJsonConverter() {
        return new Jackson2JsonMessageConverter();
    }

    private Queue durableWithDlx(String queueName, String dlxExchange, String dlqRoutingKey) {
        return QueueBuilder.durable(queueName)
                .withArgument("x-dead-letter-exchange", dlxExchange)
                .withArgument("x-dead-letter-routing-key", dlqRoutingKey)
                .build();
    }
}
