package br.gov.mt.pjc.opalab.shared.dtos;

/** Um pedido de exemplo da loja (data.lab.dados.pedidos). */
public record PedidoDto(String id, String dono, String departamento, double valor, String status) {
}
