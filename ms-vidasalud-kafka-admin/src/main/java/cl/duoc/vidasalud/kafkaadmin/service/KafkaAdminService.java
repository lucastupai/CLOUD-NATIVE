package cl.duoc.vidasalud.kafkaadmin.service;

import cl.duoc.vidasalud.kafkaadmin.dto.TopicConfigsUpdateRequest;
import cl.duoc.vidasalud.kafkaadmin.dto.TopicCreateRequest;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.KafkaFuture;
import org.apache.kafka.common.Node;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.config.ConfigResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Servicio de administración de Kafka utilizando AdminClient.
 * Permite crear, listar, inspeccionar, modificar configuraciones/particiones y eliminar tópicos,
 * además de listar, inspeccionar (offsets y lag) y eliminar grupos de consumidores.
 */
@Service
public class KafkaAdminService {
    private static final Logger log = LoggerFactory.getLogger(KafkaAdminService.class);
    private static final long ADMIN_TIMEOUT_SECONDS = 15L;

    private final AdminClient adminClient;

    public KafkaAdminService(AdminClient adminClient) {
        this.adminClient = adminClient;
    }

    public Map<String, Object> createTopic(TopicCreateRequest request) {
        NewTopic newTopic = new NewTopic(request.name(), request.partitions(), request.replicationFactor());
        if (request.configs() != null && !request.configs().isEmpty()) {
            newTopic.configs(request.configs());
        }
        log.info("Creando tópico Kafka name='{}' partitions={} replicationFactor={} configs={}",
                request.name(), request.partitions(), request.replicationFactor(), request.configs());
        await(adminClient.createTopics(List.of(newTopic)).all(), "crear tópico " + request.name());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "CREATED");
        response.put("topic", request.name());
        response.put("partitions", request.partitions());
        response.put("replicationFactor", request.replicationFactor());
        response.put("configs", request.configs() != null ? request.configs() : Map.of());
        return response;
    }

    public List<Map<String, Object>> listTopics(boolean includeInternal) {
        Collection<TopicListing> listings = await(
                adminClient.listTopics(new ListTopicsOptions().listInternal(includeInternal)).listings(),
                "listar tópicos"
        );
        return listings.stream()
                .sorted(Comparator.comparing(TopicListing::name))
                .map(listing -> Map.<String, Object>of(
                        "name", listing.name(),
                        "internal", listing.isInternal(),
                        "topicId", listing.topicId().toString()
                ))
                .toList();
    }

    public Map<String, Object> describeTopic(String name) {
        Map<String, TopicDescription> descriptions = await(
                adminClient.describeTopics(List.of(name)).allTopicNames(),
                "describir tópico " + name
        );
        TopicDescription desc = descriptions.get(name);
        ConfigResource resource = new ConfigResource(ConfigResource.Type.TOPIC, name);
        Map<ConfigResource, Config> configsMap = await(
                adminClient.describeConfigs(List.of(resource)).all(),
                "obtener configuraciones de " + name
        );

        List<Map<String, Object>> partitions = desc.partitions().stream()
                .map(p -> Map.<String, Object>of(
                        "partition", p.partition(),
                        "leader", p.leader() != null ? p.leader().id() : -1,
                        "replicas", p.replicas().stream().map(Node::id).toList(),
                        "isr", p.isr().stream().map(Node::id).toList()
                ))
                .toList();

        Map<String, String> dynamicConfigs = new TreeMap<>();
        Config config = configsMap.get(resource);
        if (config != null) {
            config.entries().forEach(entry -> dynamicConfigs.put(entry.name(), entry.value()));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("name", desc.name());
        result.put("internal", desc.isInternal());
        result.put("partitionCount", partitions.size());
        result.put("partitions", partitions);
        result.put("configs", dynamicConfigs);
        return result;
    }

    public Map<String, Object> updateTopicConfigs(String name, TopicConfigsUpdateRequest request) {
        ConfigResource resource = new ConfigResource(ConfigResource.Type.TOPIC, name);
        List<AlterConfigOp> ops = request.configs().entrySet().stream()
                .map(entry -> new AlterConfigOp(
                        new ConfigEntry(entry.getKey(), entry.getValue()),
                        AlterConfigOp.OpType.SET
                ))
                .toList();
        log.info("Actualizando configuraciones tópico name='{}' configs={}", name, request.configs());
        await(adminClient.incrementalAlterConfigs(Map.of(resource, ops)).all(),
                "actualizar configuraciones de " + name);
        return Map.of(
                "status", "UPDATED",
                "topic", name,
                "updatedConfigs", request.configs()
        );
    }

    public Map<String, Object> updateTopicPartitions(String name, int totalPartitions) {
        log.info("Aumentando particiones de tópico name='{}' a {}", name, totalPartitions);
        await(adminClient.createPartitions(Map.of(name, NewPartitions.increaseTo(totalPartitions))).all(),
                "actualizar particiones de " + name);
        return Map.of(
                "status", "PARTITIONS_UPDATED",
                "topic", name,
                "totalPartitions", totalPartitions
        );
    }

    public void deleteTopic(String name) {
        log.info("Eliminando tópico Kafka name='{}'", name);
        await(adminClient.deleteTopics(List.of(name)).all(), "eliminar tópico " + name);
    }

    public List<Map<String, Object>> listConsumerGroups() {
        Collection<ConsumerGroupListing> groups = await(
                adminClient.listConsumerGroups().all(),
                "listar grupos de consumidores"
        );
        return groups.stream()
                .sorted(Comparator.comparing(ConsumerGroupListing::groupId))
                .map(group -> Map.<String, Object>of(
                        "groupId", group.groupId(),
                        "isSimple", group.isSimpleConsumerGroup(),
                        "state", group.state().map(Enum::name).orElse("UNKNOWN")
                ))
                .toList();
    }

    public Map<String, Object> describeConsumerGroup(String groupId) {
        ConsumerGroupDescription desc = await(
                adminClient.describeConsumerGroups(List.of(groupId)).describedGroups().get(groupId),
                "describir grupo de consumidores " + groupId
        );
        Map<TopicPartition, OffsetAndMetadata> committed = await(
                adminClient.listConsumerGroupOffsets(groupId).partitionsToOffsetAndMetadata(),
                "obtener offsets de grupo " + groupId
        );

        Map<TopicPartition, ListOffsetsResult.ListOffsetsResultInfo> endOffsets = Map.of();
        if (!committed.isEmpty()) {
            Map<TopicPartition, OffsetSpec> latestSpecs = new HashMap<>();
            committed.keySet().forEach(tp -> latestSpecs.put(tp, OffsetSpec.latest()));
            endOffsets = await(adminClient.listOffsets(latestSpecs).all(), "obtener end offsets de " + groupId);
        }

        List<Map<String, Object>> members = desc.members().stream()
                .map(m -> Map.<String, Object>of(
                        "consumerId", m.consumerId(),
                        "clientId", m.clientId(),
                        "host", m.host(),
                        "assignedPartitions", m.assignment().topicPartitions().stream()
                                .map(tp -> tp.topic() + "-" + tp.partition())
                                .sorted()
                                .toList()
                ))
                .toList();

        Map<TopicPartition, ListOffsetsResult.ListOffsetsResultInfo> finalEndOffsets = endOffsets;
        List<Map<String, Object>> offsets = committed.entrySet().stream()
                .sorted(Comparator.comparing((Map.Entry<TopicPartition, OffsetAndMetadata> e) -> e.getKey().topic())
                        .thenComparingInt(e -> e.getKey().partition()))
                .map(entry -> {
                    TopicPartition tp = entry.getKey();
                    long currentOffset = entry.getValue().offset();
                    long endOffset = finalEndOffsets.containsKey(tp) ? finalEndOffsets.get(tp).offset() : currentOffset;
                    long lag = Math.max(0L, endOffset - currentOffset);
                    return Map.<String, Object>of(
                            "topic", tp.topic(),
                            "partition", tp.partition(),
                            "currentOffset", currentOffset,
                            "endOffset", endOffset,
                            "lag", lag
                    );
                })
                .toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("groupId", desc.groupId());
        result.put("state", desc.state().name());
        result.put("coordinator", desc.coordinator() != null ? desc.coordinator().host() + ":" + desc.coordinator().port() : "N/A");
        result.put("memberCount", members.size());
        result.put("members", members);
        result.put("offsets", offsets);
        return result;
    }

    public void deleteConsumerGroup(String groupId) {
        log.info("Eliminando grupo de consumidores Kafka groupId='{}'", groupId);
        await(adminClient.deleteConsumerGroups(List.of(groupId)).all(), "eliminar grupo " + groupId);
    }

    public Map<String, Object> describeCluster() {
        DescribeClusterResult cluster = adminClient.describeCluster();
        String clusterId = await(cluster.clusterId(), "obtener clusterId");
        Node controller = await(cluster.controller(), "obtener controller");
        Collection<Node> nodes = await(cluster.nodes(), "obtener nodos");

        List<Map<String, Object>> brokers = nodes.stream()
                .sorted(Comparator.comparingInt(Node::id))
                .map(n -> Map.<String, Object>of(
                        "id", n.id(),
                        "host", n.host(),
                        "port", n.port()
                ))
                .toList();

        return Map.of(
                "clusterId", clusterId,
                "controllerId", controller != null ? controller.id() : -1,
                "brokerCount", brokers.size(),
                "brokers", brokers
        );
    }

    private <T> T await(KafkaFuture<T> future, String operation) {
        try {
            return future.get(ADMIN_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Operación Kafka interrumpida al " + operation, ex);
        } catch (TimeoutException ex) {
            throw new IllegalStateException("Timeout al " + operation + " en el clúster Kafka", ex);
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof RuntimeException runtimeEx) {
                throw runtimeEx;
            }
            throw new IllegalStateException("Error Kafka al " + operation + ": " + (cause != null ? cause.getMessage() : ex.getMessage()), ex);
        }
    }
}
