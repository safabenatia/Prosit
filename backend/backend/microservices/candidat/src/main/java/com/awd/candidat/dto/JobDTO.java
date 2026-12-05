package com.awd.candidat.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Vue locale d'une offre d'emploi reçue du microservice Job via OpenFeign.
 * Aucun Job n'est persisté dans la base du microservice Candidat.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Job data returned by the Job microservice")
public record JobDTO(

        @Schema(example = "1")
        Long id,

        @Schema(example = "Java Spring Boot Developer")
        String name,

        @Schema(example = "true")
        boolean available
) {
}
