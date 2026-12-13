# Autorização a partir de um JWT: o input traz só o cabeçalho Authorization.
# O OPA busca a JWKS do emissor, confere assinatura, exp, iss e aud, e lê os papéis
# no layout do Keycloak (realm_access.roles). Trocar pelo Keycloak real = trocar a URL da JWKS.
package lab.jwt

default allow := false

config := data.lab.config.jwt

token := substring(input.authorization, 7, -1) if startswith(input.authorization, "Bearer ")

# JWKS por http.send. force_cache guarda a resposta por 60 s: depois de rotacionar a chave do
# emissor, tokens com o kid novo são recusados até o cache expirar.
jwks_resposta := http.send({
	"method": "GET",
	"url": config.jwks_url,
	"force_cache": true,
	"force_cache_duration_seconds": 60,
	"raise_error": false,
})

jwks := jwks_resposta.raw_body if jwks_resposta.status_code == 200

partes := io.jwt.decode(token)

cabecalho := partes[0]

claims := partes[1]

# decode_verify confere tudo de uma vez: assinatura (pela JWKS), exp/nbf, iss e aud
verificacao := io.jwt.decode_verify(token, {"cert": jwks, "iss": config.issuer, "aud": config.audiencia})

default valido := false

valido if verificacao[0]

# As regras abaixo repetem as conferências uma a uma só para explicar o motivo da negação
assinatura_ok if io.jwt.verify_rs256(token, jwks)

agora := time.now_ns() / 1000000000

audiencias := {claims.aud} if is_string(claims.aud)

audiencias := {a | some a in claims.aud} if is_array(claims.aud)

papeis := object.get(object.get(claims, "realm_access", {}), "roles", [])

motivos contains "sem token: envie o cabeçalho Authorization: Bearer <jwt>" if not token

motivos contains msg if {
	token
	not jwks
	msg := sprintf("JWKS indisponível em %s", [config.jwks_url])
}

kids := {k.kid | some k in json.unmarshal(jwks).keys}

kid := object.get(cabecalho, "kid", "?")

motivos contains msg if {
	jwks
	not kid in kids
	msg := sprintf("assinatura: a chave %v não está na JWKS que o OPA tem em cache (guardada por 60 s)", [kid])
}

motivos contains msg if {
	jwks
	kid in kids
	not assinatura_ok
	msg := sprintf("assinatura: inválida para a chave %v (o token foi alterado depois de assinado?)", [kid])
}

motivos contains msg if {
	claims.exp <= agora
	msg := sprintf("expirado: o token venceu em %s (UTC)", [time.format(claims.exp * 1000000000)])
}

motivos contains msg if {
	token
	not config.audiencia in object.get({"a": audiencias}, "a", set())
	msg := sprintf("aud: %v não contém %s", [object.get(claims, "aud", "(nenhuma)"), config.audiencia])
}

motivos contains msg if {
	claims.iss != config.issuer
	msg := sprintf("iss: %s não é o emissor esperado (%s)", [claims.iss, config.issuer])
}

motivos contains "papel: o token não tem papel da loja (cliente, vendedor ou gerente)" if {
	valido
	count({p | some p in papeis; p in {"cliente", "vendedor", "gerente"}}) == 0
}

allow if {
	valido
	count(motivos) == 0
}

default dados_token := {"usuario": null, "papeis": [], "kid": null}

dados_token := {
	"usuario": object.get(claims, "preferred_username", null),
	"papeis": papeis,
	"kid": object.get(cabecalho, "kid", null),
}

decisao := object.union({"allow": allow, "motivos": motivos, "valido": valido}, dados_token)
