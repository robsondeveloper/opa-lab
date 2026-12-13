package br.gov.mt.pjc.opalab.features.testes.dtos;

/** Saída de opa check ou opa fmt. */
public record SaidaProcessoDto(boolean ok, int codigoSaida, String saida) {
}
