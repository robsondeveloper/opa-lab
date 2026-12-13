# Testes das regras da loja: opa test roda toda regra que começa com test_.
# "with" troca o input (ou um dado) só durante aquela expressão.
package lab.bundle.loja_test

import data.lab.bundle.loja

camiseta := {"sku": "camiseta", "quantidade": 2}

caneca := {"sku": "caneca", "quantidade": 1}

test_frete_gratis_acima_do_minimo if {
	loja.frete_gratis with input as {"pedido": {"valor": 250, "itens": [camiseta]}}
}

test_sem_frete_gratis_abaixo_do_minimo if {
	not loja.frete_gratis with input as {"pedido": {"valor": 50, "itens": [camiseta]}}
}

test_cliente_vip_tem_frete_gratis if {
	loja.frete_gratis with input as {"pedido": {"valor": 10, "itens": [camiseta]}, "cliente": {"vip": true}}
}

test_desconto_vip if {
	loja.desconto == 10 with input as {"pedido": {"valor": 10, "itens": []}, "cliente": {"vip": true}}
}

test_sem_desconto if {
	loja.desconto == 0 with input as {"pedido": {"valor": 10, "itens": []}}
}

test_item_sem_estoque if {
	loja.itens_sem_estoque == {"caneca"} with input as {"pedido": {"valor": 10, "itens": [camiseta, caneca]}}
}

test_pode_finalizar_com_estoque if {
	loja.pode_finalizar with input as {"pedido": {"valor": 80, "itens": [camiseta]}}
}

test_nao_finaliza_sem_estoque if {
	not loja.pode_finalizar with input as {"pedido": {"valor": 80, "itens": [caneca]}}
}

test_estoque_vem_dos_dados_do_bundle if {
	loja.pode_finalizar with input as {"pedido": {"valor": 80, "itens": [caneca]}}
		with data.lab.bundle.estoque as {"caneca": 3}
}
