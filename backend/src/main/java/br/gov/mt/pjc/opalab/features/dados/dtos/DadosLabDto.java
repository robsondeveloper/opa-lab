package br.gov.mt.pjc.opalab.features.dados.dtos;

/** Base documents (push e bundle) e virtual documents (regras avaliadas). */
public record DadosLabDto(tools.jackson.databind.JsonNode base, tools.jackson.databind.JsonNode bundle, tools.jackson.databind.JsonNode virtual, String revisaoBundle) {
}
