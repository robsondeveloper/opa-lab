# Regras da loja distribuídas por BUNDLE (raiz lab/bundle): o OPA baixa, verifica a assinatura e ativa.
# Edite no módulo 7 (Bundles) e teste no módulo 6 (Testes de política).
package lab.bundle.loja

parametros := data.lab.bundle.parametros

default frete_gratis := false

frete_gratis if input.pedido.valor >= parametros.frete_gratis_acima

frete_gratis if input.cliente.vip

# else: a primeira condição que valer decide (sem conflito entre valores)
desconto := parametros.desconto_vip if {
	input.cliente.vip
} else := parametros.desconto_cupom if {
	input.pedido.cupom in parametros.cupons
} else := 0

itens_sem_estoque contains item.sku if {
	some item in input.pedido.itens
	object.get(data.lab.bundle.estoque, item.sku, 0) < item.quantidade
}

default pode_finalizar := false

pode_finalizar if {
	count(input.pedido.itens) > 0
	count(itens_sem_estoque) == 0
	input.pedido.valor <= parametros.limite_pedido
}

resumo := {
	"frete_gratis": frete_gratis,
	"desconto": desconto,
	"itens_sem_estoque": itens_sem_estoque,
	"pode_finalizar": pode_finalizar,
}
