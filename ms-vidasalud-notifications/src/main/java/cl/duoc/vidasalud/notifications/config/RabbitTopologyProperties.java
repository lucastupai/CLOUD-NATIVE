package cl.duoc.vidasalud.notifications.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "vidasalud.rabbit")
public record RabbitTopologyProperties(
        Exchanges exchanges,
        Queues queues,
        RoutingKeys routingKeys
) {
    public record Exchanges(
            String direct,
            String topic,
            String dlx
    ) {}

    public record Queues(
            String email,
            String emailDlq,
            String admission,
            String admissionDlq,
            String record,
            String recordDlq,
            String audit,
            String auditDlq
    ) {}

    public record RoutingKeys(
            String emailDirect,
            String emailDlq,
            String admissionDirect,
            String admissionDlq,
            String recordDirect,
            String recordDlq,
            String auditTopic,
            String auditDlq
    ) {}
}
