package br.gov.mt.pjc.opalab.features.opa.dtos;

import java.util.List;

/** Estado do bundle "lab" visto pelo OPA (plugin de status). */
public record StatusBundleDto(String revisaoAtiva, String ultimaRequisicao, String ultimoDownload,
                              String ultimaAtivacao, List<ErroBundleDto> erros, String versaoOpa) {
}
