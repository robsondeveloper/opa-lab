package br.gov.mt.pjc.opalab.features.testes.dtos;

/** Cobertura total e por arquivo. */
public record CoberturaDto(Double percentual, java.util.List<CoberturaArquivoDto> arquivos) {
}
