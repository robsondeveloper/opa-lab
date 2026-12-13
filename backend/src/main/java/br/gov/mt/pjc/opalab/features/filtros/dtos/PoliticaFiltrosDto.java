package br.gov.mt.pjc.opalab.features.filtros.dtos;

/** Texto atual de lab-filtros (como está no OPA) e o texto original, para restaurar. */
public record PoliticaFiltrosDto(String politica, String original) {
}
