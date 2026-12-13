package br.gov.mt.pjc.opalab.features.testes.dtos;

import java.util.List;

/** Um arquivo que o opa fmt mudaria e o diff de linhas. */
public record ArquivoFormatadoDto(String arquivo, List<LinhaDiffDto> diff) {
}
