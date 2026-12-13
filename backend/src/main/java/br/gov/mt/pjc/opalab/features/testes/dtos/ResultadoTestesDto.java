package br.gov.mt.pjc.opalab.features.testes.dtos;

/** Resultado do opa test (com cobertura). */
public record ResultadoTestesDto(boolean passou, int total, int falhas, java.util.List<TesteDto> testes, CoberturaDto cobertura) {
}
