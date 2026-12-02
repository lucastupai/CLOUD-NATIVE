package cl.duoc.vidasalud.kafkaadmin.controller;

import cl.duoc.vidasalud.kafkaadmin.dto.TopicConfigsUpdateRequest;
import cl.duoc.vidasalud.kafkaadmin.dto.TopicCreateRequest;
import cl.duoc.vidasalud.kafkaadmin.dto.TopicPartitionsUpdateRequest;
import cl.duoc.vidasalud.kafkaadmin.service.KafkaAdminService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * API REST administrativa para tópicos, configuraciones, particiones,
 * grupos de consumidores y clúster Apache Kafka.
 */
@RestController
@Validated
public class KafkaAdminController {
    private static final String NAME_REGEX = "^[a-zA-Z0-9][a-zA-Z0-9._-]{0,248}$";

    private final KafkaAdminService service;

    public KafkaAdminController(KafkaAdminService service) {
        this.service = service;
    }

    @PostMapping({"/api/kafka-admin/topics", "/api/topics", "/topics"})
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createTopic(@Valid @RequestBody TopicCreateRequest request) {
        return service.createTopic(request);
    }

    @GetMapping({"/api/kafka-admin/topics", "/api/topics", "/topics"})
    public List<Map<String, Object>> listTopics(@RequestParam(defaultValue = "false") boolean includeInternal) {
        return service.listTopics(includeInternal);
    }

    @GetMapping({"/api/kafka-admin/topics/{name}", "/api/topics/{name}", "/topics/{name}"})
    public Map<String, Object> describeTopic(
            @PathVariable @Pattern(regexp = NAME_REGEX, message = "Nombre de tópico inválido") String name) {
        return service.describeTopic(name);
    }

    @PutMapping({"/api/kafka-admin/topics/{name}/configs", "/api/topics/{name}/configs", "/topics/{name}/configs"})
    public Map<String, Object> updateTopicConfigs(
            @PathVariable @Pattern(regexp = NAME_REGEX, message = "Nombre de tópico inválido") String name,
            @Valid @RequestBody TopicConfigsUpdateRequest request) {
        return service.updateTopicConfigs(name, request);
    }

    @PutMapping({"/api/kafka-admin/topics/{name}/partitions", "/api/topics/{name}/partitions", "/topics/{name}/partitions"})
    public Map<String, Object> updateTopicPartitions(
            @PathVariable @Pattern(regexp = NAME_REGEX, message = "Nombre de tópico inválido") String name,
            @Valid @RequestBody TopicPartitionsUpdateRequest request) {
        return service.updateTopicPartitions(name, request.totalPartitions());
    }

    @DeleteMapping({"/api/kafka-admin/topics/{name}", "/api/topics/{name}", "/topics/{name}"})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTopic(
            @PathVariable @Pattern(regexp = NAME_REGEX, message = "Nombre de tópico inválido") String name) {
        service.deleteTopic(name);
    }

    @GetMapping({"/api/kafka-admin/consumer-groups", "/api/consumer-groups", "/consumer-groups"})
    public List<Map<String, Object>> listConsumerGroups() {
        return service.listConsumerGroups();
    }

    @GetMapping({"/api/kafka-admin/consumer-groups/{groupId}", "/api/consumer-groups/{groupId}", "/consumer-groups/{groupId}"})
    public Map<String, Object> describeConsumerGroup(
            @PathVariable @Pattern(regexp = NAME_REGEX, message = "ID de consumer group inválido") String groupId) {
        return service.describeConsumerGroup(groupId);
    }

    @DeleteMapping({"/api/kafka-admin/consumer-groups/{groupId}", "/api/consumer-groups/{groupId}", "/consumer-groups/{groupId}"})
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteConsumerGroup(
            @PathVariable @Pattern(regexp = NAME_REGEX, message = "ID de consumer group inválido") String groupId) {
        service.deleteConsumerGroup(groupId);
    }

    @GetMapping({"/api/kafka-admin/cluster", "/api/cluster", "/cluster"})
    public Map<String, Object> describeCluster() {
        return service.describeCluster();
    }
}
