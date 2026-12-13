package br.gov.mt.pjc.opalab.features.sistema.dtos;

/** O bundle lab: publicado pelo backend × ativo no OPA. */
public record BundleResumoDto(String revisaoAtiva, String revisaoPublicada, String ultimaAtivacao, java.util.List<br.gov.mt.pjc.opalab.features.opa.dtos.ErroBundleDto> erros) {
}
