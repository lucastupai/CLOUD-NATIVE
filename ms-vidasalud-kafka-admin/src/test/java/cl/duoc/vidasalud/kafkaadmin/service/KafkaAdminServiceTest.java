package cl.duoc.vidasalud.kafkaadmin.service;

import cl.duoc.vidasalud.kafkaadmin.dto.TopicConfigsUpdateRequest;
import cl.duoc.vidasalud.kafkaadmin.dto.TopicCreateRequest;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.common.KafkaFuture;
import org.apache.kafka.common.Uuid;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KafkaAdminServiceTest {
    @Mock AdminClient adminClient;
    @InjectMocks KafkaAdminService service;

    @Test
    void createsTopicWithPartitionsAndConfigs() {
        CreateTopicsResult result = mock(CreateTopicsResult.class);
        when(result.all()).thenReturn(KafkaFuture.completedFuture(null));
        when(adminClient.createTopics(any())).thenReturn(result);

        Map<String, Object> response = service.createTopic(new TopicCreateRequest(
                "vidasalud.test.topic", 3, (short) 3, Map.of("retention.ms", "604800000")
        ));

        assertThat(response.get("status")).isEqualTo("CREATED");
        assertThat(response.get("topic")).isEqualTo("vidasalud.test.topic");
        verify(adminClient).createTopics(any());
    }

    @Test
    void updatesTopicConfigs() {
        AlterConfigsResult result = mock(AlterConfigsResult.class);
        when(result.all()).thenReturn(KafkaFuture.completedFuture(null));
        when(adminClient.incrementalAlterConfigs(any())).thenReturn(result);

        Map<String, Object> response = service.updateTopicConfigs(
                "vidasalud.test.topic",
                new TopicConfigsUpdateRequest(Map.of("retention.ms", "172800000"))
        );

        assertThat(response.get("status")).isEqualTo("UPDATED");
        verify(adminClient).incrementalAlterConfigs(any());
    }

    @Test
    void listsTopicsAndDeletesTopic() {
        ListTopicsResult listResult = mock(ListTopicsResult.class);
        TopicListing listing = new TopicListing("vidasalud.appointments.events", Uuid.randomUuid(), false);
        when(listResult.listings()).thenReturn(KafkaFuture.completedFuture(List.of(listing)));
        when(adminClient.listTopics(any(ListTopicsOptions.class))).thenReturn(listResult);

        var topics = service.listTopics(false);
        assertThat(topics).hasSize(1);
        assertThat(topics.get(0).get("name")).isEqualTo("vidasalud.appointments.events");

        DeleteTopicsResult deleteResult = mock(DeleteTopicsResult.class);
        when(deleteResult.all()).thenReturn(KafkaFuture.completedFuture(null));
        when(adminClient.deleteTopics(List.of("vidasalud.appointments.events"))).thenReturn(deleteResult);

        service.deleteTopic("vidasalud.appointments.events");
        verify(adminClient).deleteTopics(List.of("vidasalud.appointments.events"));
    }
}
