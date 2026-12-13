package br.gov.mt.pjc.opalab.features.rego.dtos;

import tools.jackson.databind.JsonNode;

/** Texto atual de lab-rego (como está no OPA), o texto original do exemplo, um input e a regra padrão. */
public record PoliticaRegoDto(String politica, String original, JsonNode input, String regra) {
}
