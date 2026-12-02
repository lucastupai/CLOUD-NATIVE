package cl.duoc.vidasalud.analytics.messaging.kafka;

import cl.duoc.vidasalud.analytics.dto.AppointmentStreamEvent;
import cl.duoc.vidasalud.analytics.dto.ClinicalMetricEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.config.TopicConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.HashMap;
import java.util.Map;

/**
 * Configuración de consumidores Kafka, deserializadores tipados con manejo de errores,
 * reintentos controlados y Dead Letter Topics (DLT).
 */
@Configuration
@EnableConfigurationProperties(AnalyticsKafkaProperties.class)
@ConditionalOnProperty(name = "vidasalud.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class KafkaConsumerConfig {
    private static final Logger log = LoggerFactory.getLogger(KafkaConsumerConfig.class);

    @Bean
    public NewTopic appointmentsEventsDltTopic(AnalyticsKafkaProperties props) {
        var defaults = props.topicDefaults();
        return TopicBuilder.name(props.topics().appointmentsEventsDlt())
                .partitions(defaults.partitions())
                .replicas(defaults.replicationFactor())
                .config(TopicConfig.RETENTION_MS_CONFIG, defaults.dltRetentionMs())
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, String.valueOf(defaults.minInSyncReplicas()))
                .build();
    }

    @Bean
    public NewTopic analyticsMetricsDltTopic(AnalyticsKafkaProperties props) {
        var defaults = props.topicDefaults();
        return TopicBuilder.name(props.topics().analyticsMetricsDlt())
                .partitions(defaults.partitions())
                .replicas(defaults.replicationFactor())
                .config(TopicConfig.RETENTION_MS_CONFIG, defaults.dltRetentionMs())
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, String.valueOf(defaults.minInSyncReplicas()))
                .build();
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<?, ?> kafkaTemplate,
                                                 AnalyticsKafkaProperties props) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate);
        FixedBackOff backOff = new FixedBackOff(props.retryBackoffMs(), props.maxRetries());
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, backOff);
        errorHandler.addNotRetryableExceptions(IllegalArgumentException.class);
        errorHandler.setRetryListeners((record, ex, deliveryAttempt) ->
                log.warn("Reintentando mensaje Kafka topic='{}' partition={} offset={} intento={} motivo={}",
                        record.topic(), record.partition(), record.offset(), deliveryAttempt, ex.getMessage()));
        return errorHandler;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, AppointmentStreamEvent> appointmentsKafkaListenerContainerFactory(
            KafkaProperties kafkaProperties,
            ObjectProvider<SslBundles> sslBundles,
            ObjectMapper objectMapper,
            DefaultErrorHandler kafkaErrorHandler,
            AnalyticsKafkaProperties props) {
        return buildFactory(AppointmentStreamEvent.class, kafkaProperties, sslBundles, objectMapper, kafkaErrorHandler, props);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, ClinicalMetricEvent> metricsKafkaListenerContainerFactory(
            KafkaProperties kafkaProperties,
            ObjectProvider<SslBundles> sslBundles,
            ObjectMapper objectMapper,
            DefaultErrorHandler kafkaErrorHandler,
            AnalyticsKafkaProperties props) {
        return buildFactory(ClinicalMetricEvent.class, kafkaProperties, sslBundles, objectMapper, kafkaErrorHandler, props);
    }

    private <T> ConcurrentKafkaListenerContainerFactory<String, T> buildFactory(
            Class<T> targetType,
            KafkaProperties kafkaProperties,
            ObjectProvider<SslBundles> sslBundles,
            ObjectMapper objectMapper,
            DefaultErrorHandler errorHandler,
            AnalyticsKafkaProperties props) {
        Map<String, Object> consumerProps = new HashMap<>(kafkaProperties.buildConsumerProperties(sslBundles.getIfAvailable()));
        consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);
        consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);

        JsonDeserializer<T> jsonDeserializer = new JsonDeserializer<>(targetType, objectMapper);
        jsonDeserializer.addTrustedPackages("*");
        jsonDeserializer.setUseTypeHeaders(false);

        ErrorHandlingDeserializer<String> keyDeserializer = new ErrorHandlingDeserializer<>(new StringDeserializer());
        ErrorHandlingDeserializer<T> valueDeserializer = new ErrorHandlingDeserializer<>(jsonDeserializer);

        ConsumerFactory<String, T> consumerFactory = new DefaultKafkaConsumerFactory<>(
                consumerProps, keyDeserializer, valueDeserializer);

        ConcurrentKafkaListenerContainerFactory<String, T> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        factory.setCommonErrorHandler(errorHandler);
        factory.setConcurrency(props.concurrency());
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.RECORD);
        return factory;
    }
}
