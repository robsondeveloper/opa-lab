package br.gov.mt.pjc.opalab.features.dados.dtos;

/** O departamento de um usuário pelas quatro fontes. */
public record ComparacaoFontesDto(String usuario, java.util.List<FonteDto> fontes) {
}
