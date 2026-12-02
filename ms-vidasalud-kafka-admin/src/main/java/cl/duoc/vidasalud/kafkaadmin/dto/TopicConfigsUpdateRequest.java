package cl.duoc.vidasalud.kafkaadmin.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.Map;

public record TopicConfigsUpdateRequest(
        @NotEmpty(message = "Debe especificar al menos una propiedad de configuración")
        Map<String, String> configs
) {}
