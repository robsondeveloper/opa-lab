package br.gov.mt.pjc.opalab.features.openfga.dtos;

/** Árvore do expand: crua e em texto, seguindo usersets. */
public record ExpansaoFgaDto(tools.jackson.databind.JsonNode arvore, java.util.List<String> linhas) {
}
