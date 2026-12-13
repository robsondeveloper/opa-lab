package br.gov.mt.pjc.opalab.features.sistema.dtos;

/** Estado resumido para o badge do frontend. */
public record SaudeDto(String estado, String versao, double latenciaMs, String detalhe) {
}
