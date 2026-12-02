package cl.duoc.vidasalud.appointments.messaging.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

/**
 * Configuración de tópicos y productor Kafka para streaming de citas y métricas clínicas.
 */
@Configuration
@EnableConfigurationProperties(AppointmentsKafkaProperties.class)
@ConditionalOnProperty(name = "vidasalud.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class KafkaProducerConfig {

    @Bean
    public ProducerFactory<String, Object> appointmentsProducerFactory(
            KafkaProperties kafkaProperties,
            ObjectProvider<SslBundles> sslBundles) {
        return new DefaultKafkaProducerFactory<>(kafkaProperties.buildProducerProperties(sslBundles.getIfAvailable()));
    }

    @Bean
    public KafkaTemplate<String, Object> kafkaTemplate(ProducerFactory<String, Object> appointmentsProducerFactory) {
        return new KafkaTemplate<>(appointmentsProducerFactory);
    }

    @Bean
    public NewTopic appointmentsEventsTopic(AppointmentsKafkaProperties props) {
        var defaults = props.topicDefaults();
        return TopicBuilder.name(props.topics().appointmentsEvents())
                .partitions(defaults.partitions())
                .replicas(defaults.replicationFactor())
                .config(TopicConfig.RETENTION_MS_CONFIG, defaults.appointmentsRetentionMs())
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, defaults.cleanupPolicy())
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, String.valueOf(defaults.minInSyncReplicas()))
                .build();
    }

    @Bean
    public NewTopic analyticsMetricsTopic(AppointmentsKafkaProperties props) {
        var defaults = props.topicDefaults();
        return TopicBuilder.name(props.topics().analyticsMetrics())
                .partitions(defaults.partitions())
                .replicas(defaults.replicationFactor())
                .config(TopicConfig.RETENTION_MS_CONFIG, defaults.metricsRetentionMs())
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, defaults.cleanupPolicy())
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, String.valueOf(defaults.minInSyncReplicas()))
                .build();
    }
}
