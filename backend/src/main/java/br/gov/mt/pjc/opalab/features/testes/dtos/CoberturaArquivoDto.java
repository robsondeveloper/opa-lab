package br.gov.mt.pjc.opalab.features.testes.dtos;

/** Cobertura de um arquivo: linhas não executadas pelos testes. */
public record CoberturaArquivoDto(String arquivo, Double percentual, java.util.List<Integer> naoCobertas) {
}
