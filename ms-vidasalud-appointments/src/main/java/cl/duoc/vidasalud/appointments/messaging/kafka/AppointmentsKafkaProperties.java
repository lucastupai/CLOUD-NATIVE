package cl.duoc.vidasalud.appointments.messaging.kafka;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "vidasalud.kafka")
public record AppointmentsKafkaProperties(
        boolean enabled,
        Topics topics,
        TopicDefaults topicDefaults
) {
    public record Topics(
            String appointmentsEvents,
            String analyticsMetrics
    ) {}

    public record TopicDefaults(
            int partitions,
            short replicationFactor,
            int minInSyncReplicas,
            String appointmentsRetentionMs,
            String metricsRetentionMs,
            String cleanupPolicy
    ) {}
}
