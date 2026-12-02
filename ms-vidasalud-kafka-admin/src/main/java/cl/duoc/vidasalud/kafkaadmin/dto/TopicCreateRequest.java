package cl.duoc.vidasalud.kafkaadmin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.Map;

public record TopicCreateRequest(
        @NotBlank(message = "El nombre del tópico es obligatorio")
        @Pattern(regexp = "^[a-zA-Z0-9][a-zA-Z0-9._-]{0,248}$", message = "Nombre de tópico inválido")
        String name,
        @Min(value = 1, message = "Debe tener al menos 1 partición")
        @Max(value = 128, message = "Máximo 128 particiones")
        int partitions,
        @Min(value = 1, message = "El factor de replicación mínimo es 1")
        @Max(value = 10, message = "Factor de replicación máximo es 10")
        short replicationFactor,
        Map<String, String> configs
) {}
