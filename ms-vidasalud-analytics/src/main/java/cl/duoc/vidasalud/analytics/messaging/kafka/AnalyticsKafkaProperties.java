package cl.duoc.vidasalud.analytics.messaging.kafka;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "vidasalud.kafka")
public record AnalyticsKafkaProperties(
        boolean enabled,
        boolean dltAutoStartup,
        int concurrency,
        long retryBackoffMs,
        long maxRetries,
        Topics topics,
        ConsumerGroups consumerGroups,
        TopicDefaults topicDefaults
) {
    public record Topics(
            String appointmentsEvents,
            String appointmentsEventsDlt,
            String analyticsMetrics,
            String analyticsMetricsDlt
    ) {}

    public record ConsumerGroups(
            String appointments,
            String metrics,
            String dltMonitor
    ) {}

    public record TopicDefaults(
            int partitions,
            short replicationFactor,
            int minInSyncReplicas,
            String dltRetentionMs
    ) {}
}
