package br.gov.mt.pjc.opalab.features.filtros.dtos;

/** Um pedido: passa pelo filtro traduzido? E a decisão individual (allow para este pedido)? */
public record PedidoFiltradoDto(String id, String dono, String departamento, double valor, String status,
                                Boolean peloFiltro, boolean individual) {
}
