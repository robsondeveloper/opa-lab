# Política de API da loja: RBAC (papéis) + ABAC (dono do pedido, departamento, horário).
# Pergunta: "o usuário pode fazer <metodo> em /pedidos/<id>?"
# Resposta: data.lab.api.decisao = {"allow": bool, "motivos": [mensagens de negação]}
package lab.api

# Sem regra que case, allow ficaria INDEFINIDO: o default garante false.
default allow := false

# ---------- Fatos derivados do input e dos dados ----------
usuario := input.usuario.nome

papeis contains papel if some papel in input.usuario.papeis

# O departamento vem dos DADOS (data.lab.dados), não do input: muda pela API sem reemitir token.
departamento := object.get(data.lab.dados.departamentos, usuario, "nenhum")

pedido_id := input.caminho[1] if {
	count(input.caminho) == 2
	input.caminho[0] == "pedidos"
}

pedido := data.lab.dados.pedidos[pedido_id]

horario_comercial if {
	input.hora >= data.lab.dados.horario.inicio
	input.hora < data.lab.dados.horario.fim
}

# ---------- RBAC: o que cada papel pode fazer ----------
permissoes := {
	"cliente": {"GET", "POST"},
	"vendedor": {"GET", "POST", "DELETE"},
	"gerente": {"GET", "POST", "DELETE"},
}

papel_permite if {
	some papel in papeis
	input.metodo in permissoes[papel]
}

# ---------- ABAC: quem alcança qual pedido ----------
alcanca_pedido if "gerente" in papeis

alcanca_pedido if {
	"vendedor" in papeis
	pedido.departamento == departamento
}

alcanca_pedido if {
	"cliente" in papeis
	pedido.dono == usuario
}

# ---------- Motivos de negação: um conjunto, pode haver vários ----------
motivos contains msg if {
	not papel_permite
	msg := sprintf("papel: nenhum papel de %s (%s) permite %s", [usuario, concat(", ", papeis), input.metodo])
}

motivos contains msg if {
	pedido_id
	not pedido
	msg := sprintf("pedido: o pedido %s não existe", [pedido_id])
}

motivos contains msg if {
	pedido
	not alcanca_pedido
	"cliente" in papeis
	msg := sprintf("dono: o pedido %s é de %s, não de %s", [pedido_id, pedido.dono, usuario])
}

motivos contains msg if {
	pedido
	not alcanca_pedido
	"vendedor" in papeis
	msg := sprintf("departamento: o pedido %s é de %s e %s atende %s", [pedido_id, pedido.departamento, usuario, departamento])
}

motivos contains msg if {
	input.metodo == "DELETE"
	not "gerente" in papeis
	not horario_comercial
	h := data.lab.dados.horario
	msg := sprintf("horário: cancelar só no horário comercial (%vh às %vh); são %vh", [h.inicio, h.fim, input.hora])
}

allow if {
	papel_permite
	count(motivos) == 0
}

decisao := {"allow": allow, "motivos": motivos}

# ---------- Módulo 5: o mesmo dado vindo de quatro fontes ----------
# input = {"usuario": "bruno"}

# 1. Push pela API REST (PUT /v1/data/lab/dados/departamentos): muda na hora
fonte_push := data.lab.dados.departamentos[input.usuario]

# 2. Dentro do bundle (data.lab.bundle): muda só quando o OPA ativa a próxima revisão
fonte_bundle := data.lab.bundle.departamentos[input.usuario]

# 3. http.send a cada decisão: sempre fresco, mas paga a latência (e depende do serviço estar no ar)
fonte_http := valor if {
	is_string(input.usuario)
	resposta := http.send({"method": "GET", "url": data.lab.config.departamentos_url, "raise_error": false})
	valor := resposta.body[input.usuario]
}

# 4. http.send com cache: rápido depois da primeira vez, mas pode ficar até 30 s desatualizado
fonte_http_cache := valor if {
	is_string(input.usuario)
	resposta := http.send({
		"method": "GET",
		"url": data.lab.config.departamentos_url,
		"force_cache": true,
		"force_cache_duration_seconds": 30,
		"raise_error": false,
	})
	valor := resposta.body[input.usuario]
}
