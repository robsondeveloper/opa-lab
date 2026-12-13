package br.gov.mt.pjc.opalab.features.sistema.dtos;

/** Visão geral da tela Início. */
public record StatusDto(OpaStatusDto opa, OpenFgaResumoDto openfga, EmissorResumoDto emissor, long decisoesRecebidas) {
}
