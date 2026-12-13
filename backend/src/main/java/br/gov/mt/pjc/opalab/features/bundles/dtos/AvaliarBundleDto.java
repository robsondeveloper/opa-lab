package br.gov.mt.pjc.opalab.features.bundles.dtos;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

@Getter
@Setter
@NoArgsConstructor
public class AvaliarBundleDto {
    @NotNull(message = "Informe o input (um objeto JSON)")
    private JsonNode input;
}
