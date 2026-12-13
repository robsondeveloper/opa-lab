# Primeiros passos em Rego (v1). Edite à vontade e clique em Avaliar.
# O pacote define o caminho: estas regras viram data.lab.rego.<regra>.
package lab.rego

# Sem esta linha, um input que não casa com nenhuma regra deixa "allow" INDEFINIDO (não false).
default allow := false

# Gerente pode tudo
allow if input.usuario.papel == "gerente"

# Vendedor só lê (as duas condições precisam valer: é um E lógico)
allow if {
	input.usuario.papel == "vendedor"
	input.acao == "ler"
}

# Regra parcial (contains): um conjunto com cada item sem estoque
sem_estoque contains item.sku if {
	some item in input.pedido.itens
	item.quantidade > item.disponivel
}

# every: verdadeiro só se TODOS os itens tiverem estoque
estoque_ok if {
	every item in input.pedido.itens {
		item.disponivel >= item.quantidade
	}
}
