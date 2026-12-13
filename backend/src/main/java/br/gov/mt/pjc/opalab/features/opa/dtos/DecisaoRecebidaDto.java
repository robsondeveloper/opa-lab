package br.gov.mt.pjc.opalab.features.opa.dtos;

import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

/**
 * Um decision log como o OPA enviou: o input aparece como chegou (só JWTs são mascarados), para ver o
 * efeito do system.log.mask; {@code removidos} é o campo "erased" (o que o OPA apagou).
 */
public record DecisaoRecebidaDto(String decisionId, String quando, String caminho, Map<String, String> revisoes,
                                 JsonNode input, JsonNode resultado, List<String> removidos, JsonNode metricas,
                                 String requisitadoPor) {
}
