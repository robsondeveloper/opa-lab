package br.gov.mt.pjc.opalab.features.decisoes.dtos;

/** Decision logs recebidos (mais recentes primeiro). */
public record DecisoesDto(boolean mascaramentoAtivo, long total, java.util.List<br.gov.mt.pjc.opalab.features.opa.dtos.DecisaoRecebidaDto> decisoes) {
}
