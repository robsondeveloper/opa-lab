package br.gov.mt.pjc.opalab.features.api.dtos;

import tools.jackson.databind.JsonNode;

import java.util.List;

/** Decisão de data.lab.api.decisao: allow + motivos, o input enviado e o decision_id do log. */
public record DecisaoApiDto(boolean allow, List<String> motivos, JsonNode input, String decisionId,
                            List<String> explicacao, JsonNode proveniencia, JsonNode metricas) {
}
