package br.gov.mt.pjc.opalab.features.sistema.dtos;

/** Visão geral do OPA. */
public record OpaStatusDto(String versao, boolean saudavel, BundleResumoDto bundle, java.util.List<PoliticaResumoDto> politicas, tools.jackson.databind.JsonNode config) {
}
