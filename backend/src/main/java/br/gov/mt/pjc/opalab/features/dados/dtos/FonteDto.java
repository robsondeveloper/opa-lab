package br.gov.mt.pjc.opalab.features.dados.dtos;

/** O mesmo dado lido por uma das quatro fontes. */
public record FonteDto(String fonte, String regra, String valor, Double avaliacaoMs, String descricao) {
}
