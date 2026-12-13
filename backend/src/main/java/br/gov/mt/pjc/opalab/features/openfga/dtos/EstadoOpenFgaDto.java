package br.gov.mt.pjc.opalab.features.openfga.dtos;

/** Store lab: modelo (DSL) e tuplas. */
public record EstadoOpenFgaDto(String storeId, String modeloId, String dsl, java.util.List<TuplaDto> tuplas) {
}
