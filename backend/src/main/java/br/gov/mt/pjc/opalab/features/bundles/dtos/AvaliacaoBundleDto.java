package br.gov.mt.pjc.opalab.features.bundles.dtos;

import tools.jackson.databind.JsonNode;

/** Resultado de data.lab.bundle.loja.resumo e a revisão que decidiu (provenance). */
public record AvaliacaoBundleDto(JsonNode resultado, String revisao) {
}
