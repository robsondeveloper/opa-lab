package br.gov.mt.pjc.opalab.features.opa.dtos;

import br.gov.mt.pjc.opalab.shared.dtos.ChamadaDto;

import java.util.List;

/**
 * Mensagem do SSE /v1/opa/eventos: algo que o OPA fez com o backend (baixou o bundle, enviou decision
 * logs, mandou status). {@code chamada} vai para o terminal (null nas consultas 304, para não poluir).
 */
public record EventoOpaDto(String tipo, String quando, String resumo, List<DecisaoRecebidaDto> decisoes,
                           StatusBundleDto status, Integer statusHttp, ChamadaDto chamada) {
}
