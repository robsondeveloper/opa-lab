package br.gov.mt.pjc.opalab.features.rego.dtos;

import tools.jackson.databind.JsonNode;

/** O mesmo pedido avaliado pelo binário (opa eval). disponivel=false sem o binário. */
public record ResultadoCliDto(String estado, JsonNode resultado, boolean disponivel) {
}
