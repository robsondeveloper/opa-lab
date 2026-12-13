package br.gov.mt.pjc.opalab.features.testes.dtos;

/** Uma linha do diff: tipo "+" (entra), "-" (sai), " " (contexto) ou "…" (trecho igual omitido). */
public record LinhaDiffDto(String tipo, Integer numero, String texto) {
}
