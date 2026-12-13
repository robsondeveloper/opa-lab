package br.gov.mt.pjc.opalab.features.rego.dtos;

import tools.jackson.databind.JsonNode;

import java.util.List;

/** Resultado pela API REST e pelo opa eval, o trace (explain=full) e as métricas. */
public record AvaliacaoRegoDto(String estado, JsonNode resultado, List<String> explicacao, JsonNode metricas,
                               ResultadoCliDto cli, boolean iguais) {
}
