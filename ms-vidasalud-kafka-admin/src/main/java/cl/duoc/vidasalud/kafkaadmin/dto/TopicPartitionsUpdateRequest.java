package cl.duoc.vidasalud.kafkaadmin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record TopicPartitionsUpdateRequest(
        @Min(value = 1, message = "El total de particiones debe ser al menos 1")
        @Max(value = 128, message = "Máximo 128 particiones")
        int totalPartitions
) {}
