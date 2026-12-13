package br.gov.mt.pjc.opalab.features.emissor.dtos;

import tools.jackson.databind.JsonNode;

import java.time.Instant;

/** JWT emitido, inteiro (exceção didática: a tela mostra cabeçalho e payload; o terminal mascara). */
public record TokenEmitidoDto(String token, String kid, Instant expiraEm, JsonNode cabecalho, JsonNode payload) {
}
