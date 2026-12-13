package br.gov.mt.pjc.opalab.features.filtros.dtos;

import tools.jackson.databind.JsonNode;

import java.util.List;

/**
 * Consultas residuais (legíveis), o WHERE do tradutor do lab, o SQL nativo do OPA e a conferência com
 * as decisões individuais. aviso explica quando o tradutor do lab não cobre um operador.
 */
public record FiltroDto(String usuario, List<List<String>> consultas, String where, String sqlNativo, String aviso,
                        JsonNode residual, List<PedidoFiltradoDto> pedidos, Boolean confere) {
}
