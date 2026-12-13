package br.gov.mt.pjc.opalab.features.sistema.dtos;

/** Visão geral do OpenFGA. */
public record OpenFgaResumoDto(boolean disponivel, String storeId, String modeloId, int tuplas) {
}
