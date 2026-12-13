package br.gov.mt.pjc.opalab.features.testes.dtos;

/** Um teste da suíte (regra test_*). */
public record TesteDto(String pacote, String nome, boolean ok, double duracaoMs, String falha) {
}
