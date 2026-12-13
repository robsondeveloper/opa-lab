# "Quais pedidos o usuário pode ver?" sem avaliar pedido por pedido.
# A Compile API avalia esta política com input.pedido DESCONHECIDO (partial evaluation) e devolve
# as condições que sobram: elas viram um WHERE para o banco.
package lab.filtros

# METADATA
# description: Pedidos que o usuário pode ver
# compile:
#   unknowns: [input.pedido]
allow if "gerente" in input.usuario.papeis

# Vendedor vê os pedidos do seu departamento (dado conhecido: sai como constante no WHERE)
allow if {
	"vendedor" in input.usuario.papeis
	input.pedido.departamento == data.lab.dados.departamentos[input.usuario.nome]
}

# Cliente vê os próprios pedidos
allow if {
	"cliente" in input.usuario.papeis
	input.pedido.dono == input.usuario.nome
}
