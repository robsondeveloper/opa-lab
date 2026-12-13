# OPA Lab — contrato da API REST

Backend Quarkus em `http://localhost:28380`. Todos os recursos ficam sob **`/v1`**: `/v1/rego/avaliar` é o
backend (porta 28380); o `caminho` de cada `Chamada` mostrada no terminal, como `/v1/data/lab/api/decisao`
(OPA, porta 28181) ou `/stores/01J…/check` (OpenFGA, porta 38082), é a URL **no servidor chamado**. Os dois
têm `/v1` no caminho por coincidência: a API REST do OPA também é versionada assim. Swagger e health check
ficam em `http://localhost:28380/q/...`.

O backend fala com o OPA e com o OpenFGA **sempre por HTTP** (`java.net.http.HttpClient`, sem SDK) e
executa o binário `opa` (`opa eval`, `opa test`, `opa check`, `opa fmt`, `opa build`, `opa sign`) num
diretório temporário por execução. Ele também faz três papéis que o OPA consome:

| Papel | Endpoints | Quem chama |
|---|---|---|
| **Servidor de bundles** | `GET /v1/opa/bundles/lab.tar.gz` | o OPA, a cada 10–20 s (`If-None-Match`) |
| **Receptor** de decision logs e status | `POST /v1/opa/logs` (gzip), `POST /v1/opa/status` | o OPA, em lote |
| **Mini-emissor de JWT** | `GET /v1/emissor/jwks.json` | a política `lab.jwt` (`http.send`) |
| Serviço "remoto" de departamentos | `GET /v1/dados/externos/departamentos` | a política `lab.api` (`http.send`) |

Esses endpoints devolvem o formato que o OPA espera (sem envelope). O OPA os acessa por
`http://backend:28380`, a rede interna do compose, e nunca por `localhost`.

## Envelope didático

Toda resposta de sucesso vem embrulhada em `Resultado<T>`:

```jsonc
{
  "dados": { /* T */ },
  "chamadas": [ /* Chamada[] — na ordem em que aconteceram */ ],
  "duracaoMs": 14.7            // duração total da requisição no backend
}
```

```jsonc
// REST do OPA
{
  "alvo": "OPA",
  "cli": "curl -s -X POST http://localhost:28181/v1/data/lab/api/decisao -H \"Content-Type: application/json\" -d '{\"input\":{...}}'",
  "metodo": "POST",
  "caminho": "/v1/data/lab/api/decisao?metrics=true",
  "status": 200,
  "duracaoMs": 2.1,
  "identidade": "anônimo (--authentication=off)",
  "cabecalhos": ["Content-Type: application/json"],
  "corpo": "{\"input\":{\"metodo\":\"GET\",\"caminho\":[\"pedidos\",\"101\"],...}}",
  "resposta": "{\"decision_id\":\"7c1e…\",\"result\":{\"allow\":true,\"motivos\":[]}}",
  "erro": null                 // null no sucesso e nos status que o backend esperava
}
// REST do OpenFGA (CLI fga pela imagem openfga/cli, na rede do compose)
{ "alvo": "OPENFGA",
  "cli": "docker run --rm --network opa-lab_default openfga/cli:v0.9.0 query check --api-url http://openfga:38082 --store-id 01J… user:carla viewer document:balanco",
  "metodo": "POST", "caminho": "/stores/01J…/check", "status": 200, "identidade": "anônimo (authn none)", ... }
// Binário opa executado pelo backend
{ "alvo": "PROCESSO",
  "cli": "mkdir -p bundle && curl -s http://localhost:28380/v1/bundle/espaco.tar.gz | tar xz -C bundle && docker run --rm -v \"$PWD/bundle:/bundle\" openpolicyagent/opa:1.23.2 test -v /bundle",
  "metodo": "EXEC", "caminho": "/tmp/opa-lab-8123/bundle", "status": 0,   // exit code
  "identidade": "backend (uid 1001)", "corpo": "opa test -v --format json /tmp/opa-lab-8123/bundle\n\n# arquivos: lab/bundle/loja.rego, …",
  "resposta": "{ \"…saída do processo…\" }", ... }
// Mini-emissor de JWT (feito pelo próprio backend)
{ "alvo": "EMISSOR", "cli": "curl -s -X POST http://localhost:28380/v1/emissor/tokens -H \"Content-Type: application/json\" -d '{\"usuario\":\"bruno\",...}'",
  "metodo": "ASSINAR", "caminho": "kid lab-2026…-1", "status": null, "identidade": "emissor do lab",
  "resposta": "{\"token\":\"eyJh••••\",\"payload\":{...}}", ... }
// Evento que o OPA enviou ao backend (chega pelo SSE /v1/opa/eventos e vai para o terminal)
{ "alvo": "EVENTO", "cli": "curl -sN http://localhost:28380/v1/opa/eventos",
  "metodo": "EVENTO", "caminho": "POST /v1/opa/logs (3 decisões)", "status": null, "identidade": "OPA (opa-lab-opa)", ... }
```

| Alvo | `metodo` | `caminho` | `status` |
|---|---|---|---|
| `OPA`, `OPENFGA` | verbo HTTP | path + query no servidor | status HTTP |
| `PROCESSO` | `EXEC` | diretório de trabalho | exit code do processo |
| `EMISSOR` | `ASSINAR`, `ROTACIONAR` | `kid` usado | `null` |
| `EVENTO` | `EVENTO` | o que o OPA enviou (`GET /v1/opa/bundles/lab.tar.gz`, `POST /v1/opa/logs`, `POST /v1/opa/status`) | status devolvido ao OPA, ou `null` |

### Mascaramento

Aparecem como os 4 primeiros caracteres + `••••` (valores com menos de 8 caracteres viram `••••`):
`token`, `authorization`, `senha`, `cartao`, `password`, `secret`, `chave_privada`, cabeçalhos `Authorization`
e **qualquer valor com formato de JWT** (`eyJ…​.eyJ…​.…`), inclusive dentro do `input` enviado ao OPA e
dos decision logs reenviados ao navegador. `corpo` e `resposta` são truncados em 4.000 caracteres, com o
sufixo `… (+N caracteres)`.

Exceção didática: `POST /v1/emissor/tokens` devolve o JWT inteiro em `dados` (a tela mostra cabeçalho e
payload); o terminal continua mascarado. O que o aluno digita no input do editor de Rego aparece como foi
enviado, exceto os campos sensíveis acima.

O mascaramento **dentro do OPA** (`system.log.mask`, módulo 8) é outra coisa: ele apaga campos do decision
log antes de o OPA enviá-lo. O backend mostra o log como chegou.

### Erros

```jsonc
{ "status": 400, "mensagem": "O OPA recusou a política: rego_parse_error: unexpected } token (linha 7, coluna 1)", "chamadas": [ /* até o erro */ ] }
```

| Situação | Status |
|---|---|
| Validação (Bean Validation) | 400 — formato padrão do Quarkus (`violations[]`), sem `chamadas` |
| OPA recusou (erro de compilação, conflito com as raízes do bundle), OpenFGA recusou (tupla inválida, modelo inválido) | 400 ou 409, com a mensagem original |
| Bloqueado pelo console do lab | 400 |
| Não existe (política, store, documento) | 404 |
| OPA ou OpenFGA fora do ar, store `lab` ausente, binário `opa` indisponível | 503, com mensagem que orienta o aluno |
| Timeout (OPA, OpenFGA ou processo de 30 s) | 504 |

Datas em ISO-8601 (`2026-12-12T15:04:05Z`). Durações em segundos inteiros (`ttlSegundos`).

---

## Sistema — `/v1/sistema`

### `GET /v1/sistema/saude` → `Resultado<Saude>`
Badge de status (o frontend chama em silêncio a cada 15 s). **Nunca falha.** Lê `GET /health?bundles`,
`GET /v1/policies` (OPA) e `GET /stores` (OpenFGA).
```jsonc
{ "estado": "ATIVO", "versao": "1.23.2", "latenciaMs": 3.1, "detalhe": "OPA com o bundle ativo, 4 políticas e store lab no OpenFGA" }
// estado: "ATIVO" | "DEGRADADO" (OPA no ar, mas sem bundle, sem as políticas do lab, ou OpenFGA sem o store lab)
//       | "INDISPONIVEL" (OPA não responde)
```

### `GET /v1/sistema/status` → `Resultado<Status>`
Visão geral da tela Início: `GET /health?bundles`, `GET /v1/status`, `GET /v1/policies`, `GET /v1/config`
(OPA); `GET /stores`, `GET /stores/{id}/authorization-models` (OpenFGA).
```jsonc
{
  "opa": {
    "versao": "1.23.2",
    "saudavel": true,                       // /health?bundles respondeu 200
    "bundle": { "revisaoAtiva": "r3-211504", "revisaoPublicada": "r3-211504", "ultimaAtivacao": "2026-12-12T21:15:09Z", "erros": [] },
    "politicas": [ { "id": "lab-api", "linhas": 74 } ],
    "config": { /* GET /v1/config: config efetiva do OPA (services, bundles, decision_logs, keys…) */ }
  },
  "openfga": { "disponivel": true, "storeId": "01JF…", "modeloId": "01JF…", "tuplas": 7 },
  "emissor": { "kidAtual": "lab-20261212-1", "chaves": 1, "issuer": "http://backend:28380/v1/emissor" },
  "decisoesRecebidas": 42
}
```

### `POST /v1/sistema/preparar` → `Resultado<Preparacao>`
Cria (de forma idempotente) tudo o que o lab usa. Roda sozinho na subida (`lab.inicializar=true`).
```jsonc
{ "passos": [
  { "descricao": "Política lab-rego (PUT /v1/policies/lab-rego)", "situacao": "JA_EXISTIA" },
  { "descricao": "Política lab-api", "situacao": "CRIADO" },
  { "descricao": "Política lab-jwt", "situacao": "JA_EXISTIA" },
  { "descricao": "Política lab-filtros", "situacao": "JA_EXISTIA" },
  { "descricao": "Documento data.lab.dados (departamentos, horário, pedidos)", "situacao": "JA_EXISTIA" },
  { "descricao": "Documento data.lab.config (URL da JWKS e do serviço de departamentos)", "situacao": "ATUALIZADO" },
  { "descricao": "Bundle lab publicado (revisão r1-211504)", "situacao": "JA_EXISTIA" },
  { "descricao": "Store lab no OpenFGA", "situacao": "JA_EXISTIA" },
  { "descricao": "Modelo de autorização (user, folder, document)", "situacao": "JA_EXISTIA" },
  { "descricao": "7 tuplas de exemplo", "situacao": "JA_EXISTIA" }
] }
// situacao: "CRIADO" | "JA_EXISTIA" | "ATUALIZADO"
```
`lab-rego`, `lab-filtros` e `data.lab.dados` são editados nos módulos: o preparar só os cria quando
faltam. `lab-api`, `lab-jwt` e `data.lab.config` são sincronizados com o código.

### `POST /v1/sistema/recriar` → `Resultado<Preparacao>`
Apaga as políticas `lab-*` e `teste-*`, `data.lab.dados`, `data.lab.config`, o store `lab` do OpenFGA, as
decisões recebidas e as edições do bundle (nova revisão com os arquivos originais), e roda o preparar.

### `GET /v1/sistema/credenciais` → `Resultado<Credenciais>`
```jsonc
{
  "enderecos": [ { "nome": "API REST do OPA", "url": "http://localhost:28181/v1/data" }, ... ],
  "personas": [ { "usuario": "ana", "papeis": ["gerente"], "departamento": "gerencia", "descricao": "pode tudo, a qualquer hora" }, ... ],
  "comandos": [ "curl -s http://localhost:28181/v1/policies | jq '.result[].id'", ... ]
}
```

---

## Emissor de JWT — `/v1/emissor`

### `GET /v1/emissor/jwks.json` → JWKS cru (sem envelope)
```jsonc
{ "keys": [ { "kty": "RSA", "kid": "lab-20261212-1", "use": "sig", "alg": "RS256", "n": "…", "e": "AQAB" } ] }
```
Depois de uma rotação, a chave anterior continua publicada (tokens antigos seguem válidos até expirar).

### `GET /v1/emissor/chaves` → `Resultado<ChavesEmissor>`
```jsonc
{ "issuer": "http://backend:28380/v1/emissor", "jwksUrlInterna": "http://backend:28380/v1/emissor/jwks.json?instancia=3f2a",
  "kidAtual": "lab-20261212-2", "chaves": [ { "kid": "lab-20261212-2", "criadaEm": "…", "atual": true }, { "kid": "lab-20261212-1", "criadaEm": "…", "atual": false } ] }
```

### `POST /v1/emissor/tokens` → `Resultado<TokenEmitido>`
Emite um JWT RS256 no **layout do Keycloak**.
```jsonc
// request
{ "usuario": "bruno", "papeis": ["vendedor"], "departamento": "vendas", "aud": "lab-api", "ttlSegundos": 300 }
// dados
{ "token": "eyJhbGciOiJSUzI1NiIsImtpZCI6…", "kid": "lab-20261212-1", "expiraEm": "2026-12-12T21:20:00Z",
  "cabecalho": { "alg": "RS256", "kid": "lab-20261212-1", "typ": "JWT" },
  "payload": { "iss": "http://backend:28380/v1/emissor", "sub": "…", "aud": "lab-api", "azp": "lab-spa", "exp": 1765574400, "iat": …,
               "preferred_username": "bruno", "departamento": "vendas", "realm_access": { "roles": ["vendedor"] } } }
```

### `POST /v1/emissor/chaves/rotacionar` → `Resultado<ChavesEmissor>`
Gera um par RSA novo (novo `kid`) e passa a assinar com ele.

---

## OPA → backend — `/v1/opa` (consumido pelo OPA)

| Endpoint | Função |
|---|---|
| `GET /v1/opa/bundles/lab.tar.gz` | Bundle assinado da revisão publicada. `ETag: "<revisão>"`; com `If-None-Match` igual responde `304` |
| `POST /v1/opa/logs` | Lote de decision logs (`Content-Encoding: gzip`, array JSON). Guarda os últimos 500 |
| `POST /v1/opa/status` | Status do OPA (bundles, plugins, decision logs) |
| `GET /v1/opa/eventos` | **SSE** (`text/event-stream`) para o navegador: `EventoOpa` a cada download, lote de logs ou status |

```jsonc
// EventoOpa (cada mensagem do SSE)
{ "tipo": "DECISOES",            // "BUNDLE" | "DECISOES" | "STATUS"
  "quando": "2026-12-12T21:15:09Z",
  "resumo": "3 decisões recebidas",
  "decisoes": [ /* DecisaoRecebida[] quando tipo = DECISOES */ ],
  "status": { /* StatusBundle quando tipo = STATUS */ },
  "chamada": { /* Chamada com alvo EVENTO, para o terminal */ } }
```

---

## Rego — `/v1/rego` (módulo 2)

### `GET /v1/rego/politica` → `Resultado<PoliticaRego>`
Texto atual de `lab-rego` (`GET /v1/policies/lab-rego`), o texto original do exemplo (para restaurar) e um
input de exemplo.
```jsonc
{ "politica": "package lab.rego\n\ndefault allow := false\n…", "original": "# Primeiros passos em Rego…", "input": { "usuario": { "nome": "bruno", "papel": "vendedor" }, … }, "regra": "allow" }
```

### `POST /v1/rego/avaliar` → `Resultado<AvaliacaoRego>`
Grava a política (`PUT /v1/policies/lab-rego`), avalia pela API
(`POST /v1/data/lab/rego/<regra>?explain=full&metrics=true&pretty=true`) e pelo binário
(`opa eval -d politica.rego -i input.json 'data.lab.rego.<regra>' --format json`), e compara.
```jsonc
// request
{ "politica": "package lab.rego\n…", "input": { … }, "regra": "allow" }
// dados
{
  "estado": "NEGADO",               // "PERMITIDO" (true) | "NEGADO" (false) | "INDEFINIDO" (sem result) | "VALOR" (outro valor)
  "resultado": false,               // null quando indefinido
  "explicacao": [ "query:1  Enter data.lab.rego.allow = _", "…" ],
  "metricas": { "timer_rego_query_eval_ns": 41250, … },
  "cli": { "estado": "NEGADO", "resultado": false, "disponivel": true },   // disponivel=false sem o binário opa
  "iguais": true                    // API e opa eval chegaram ao mesmo resultado
}
```
Erro de sintaxe ou compilação → **400** com a mensagem do OPA, linha e coluna.

---

## Políticas de API (RBAC e ABAC) — `/v1/api` (módulos 3 e 8)

### `GET /v1/api/cenario` → `Resultado<CenarioApi>`
Personas, pedidos e horário comercial (`GET /v1/data/lab/dados`).
```jsonc
{ "personas": [ { "usuario": "carla", "papeis": ["cliente"], "departamento": null, "descricao": "…" } ],
  "pedidos": [ { "id": "101", "dono": "carla", "departamento": "vendas", "valor": 250.0, "status": "pago" } ],
  "departamentos": { "ana": "gerencia", "bruno": "vendas" },
  "horario": { "inicio": 8, "fim": 18 } }
```

### `POST /v1/api/decisao` → `Resultado<DecisaoApi>`
`POST /v1/data/lab/api/decisao?metrics=true[&explain=full&pretty=true][&provenance=true]`.
```jsonc
// request
{ "usuario": "bruno", "metodo": "DELETE", "caminho": "/pedidos/101", "hora": 20,
  "senha": "segredo-123", "cartao": null,         // opcionais: só para ver o mascaramento (módulo 8)
  "explicar": false, "proveniencia": false }
// dados
{ "allow": false, "motivos": ["fora do horário comercial (8h às 18h): são 20h"],
  "input": { "metodo": "DELETE", "caminho": ["pedidos", "101"], "usuario": { "nome": "bruno", "papeis": ["vendedor"] }, "hora": 20 },
  "decisionId": "7c1e2d8a-…",
  "explicacao": null,                 // string[] quando explicar=true
  "proveniencia": null,               // objeto quando proveniencia=true (versão do OPA, revisão dos bundles)
  "metricas": { "timer_server_handler_ns": 410200 } }
```

---

## JWT e identidade — `/v1/jwt` (módulo 4)

### `POST /v1/jwt/avaliar` → `Resultado<DecisaoJwt>`
`POST /v1/data/lab/jwt/decisao` com `input.authorization = "Bearer <token>"`. A política busca a JWKS com
`http.send` (`force_cache`, 60 s) e usa `io.jwt.decode_verify`.
```jsonc
// request
{ "token": "eyJhbGciOi…", "metodo": "GET", "caminho": "/pedidos/101" }
// dados
{ "allow": false, "motivos": ["token expirado em 2026-12-12T21:15:09Z"], "valido": false,
  "usuario": "bruno", "papeis": ["vendedor"], "kid": "lab-20261212-1", "jwksUrl": "http://backend:28380/v1/emissor/jwks.json?instancia=3f2a" }
```

---

## Dados externos — `/v1/dados` (módulo 5)

### `GET /v1/dados` → `Resultado<DadosLab>`
*Base documents* (`GET /v1/data/lab/dados`, `GET /v1/data/lab/bundle`) e *virtual documents*
(`GET /v1/data/lab/api`, regras avaliadas sem input).
```jsonc
{ "base": { /* data.lab.dados */ }, "bundle": { /* data.lab.bundle (inclui as regras do bundle) */ }, "virtual": { /* data.lab.api */ }, "revisaoBundle": "r1-211504" }
```

### `PUT /v1/dados/departamentos/{usuario}` → `Resultado<Departamentos>`
Muda o departamento de alguém pela API (push): `PUT /v1/data/lab/dados/departamentos`.
```jsonc
// request
{ "departamento": "financeiro" }
// dados
{ "departamentos": { "ana": "gerencia", "bruno": "financeiro" } }
```

### `POST /v1/dados/comparar` → `Resultado<ComparacaoFontes>`
Avalia o departamento de um usuário pelas quatro fontes: `POST /v1/data/lab/api/fonte_push`,
`fonte_bundle`, `fonte_http` (`http.send` sem cache) e `fonte_http_cache` (`force_cache`, 30 s).
```jsonc
// request
{ "usuario": "bruno" }
// dados
{ "usuario": "bruno", "fontes": [
  { "fonte": "PUSH", "regra": "fonte_push", "valor": "financeiro", "avaliacaoMs": 0.05, "descricao": "data.lab.dados, gravado pela API" },
  { "fonte": "BUNDLE", "regra": "fonte_bundle", "valor": "vendas", "avaliacaoMs": 0.04, "descricao": "data.lab.bundle, muda só na próxima revisão" },
  { "fonte": "HTTP_SEND", "regra": "fonte_http", "valor": "vendas", "avaliacaoMs": 82.3, "descricao": "http.send a cada decisão" },
  { "fonte": "HTTP_SEND_CACHE", "regra": "fonte_http_cache", "valor": "vendas", "avaliacaoMs": 0.3, "descricao": "http.send com force_cache (30 s)" } ] }
```

### `GET /v1/dados/externos/departamentos` → mapa cru (sem envelope)
O "serviço remoto" que o `http.send` consulta. Demora 80 ms de propósito.

---

## Bundle — `/v1/bundle` (módulos 6 e 7)

O backend guarda um **espaço de trabalho** com os arquivos do bundle (raízes `lab/bundle` e `system/log`).
Testes, `check` e `fmt` rodam sobre ele; publicar gera uma nova revisão.

### `GET /v1/bundle` → `Resultado<EstadoBundle>`
```jsonc
{ "arquivos": [ { "caminho": "lab/bundle/loja.rego", "conteudo": "package lab.bundle.loja\n…", "modificado": false } ],
  "manifesto": { "revision": "r2-211933", "roots": ["lab/bundle", "system/log"] },
  "revisaoPublicada": "r2-211933", "revisaoAtiva": "r2-211933",
  "consultasDoOpa": 14,   // quantas vezes o OPA buscou o bundle desde a subida (200 ou 304)
  "publicacoes": [ { "revisao": "r2-211933", "modo": "NORMAL", "quando": "…", "tamanhoBytes": 2310, "assinado": true } ],
  "status": { /* StatusBundle */ } }
```

### `PUT /v1/bundle/arquivos` → `Resultado<ArquivoBundle>`
Salva um arquivo do espaço de trabalho (só `lab/bundle/*.rego`, `lab/bundle/*.json` e `system/log/*.rego`).
```jsonc
{ "caminho": "lab/bundle/loja.rego", "conteudo": "package lab.bundle.loja\n…" }
```

### `POST /v1/bundle/restaurar` → `Resultado<EstadoBundle>`
Volta o espaço de trabalho aos arquivos originais (não publica).

### `POST /v1/bundle/publicar` → `Resultado<Publicacao>`
```jsonc
// request
{ "modo": "NORMAL" }   // "NORMAL" | "SEM_COMPILAR" | "ADULTERADO"
// dados
{ "revisao": "r3-212004", "modo": "NORMAL", "tamanhoBytes": 2318, "assinado": true, "arquivos": ["/lab/bundle/loja.rego", "…"],
  "mensagem": "Publicado: o OPA busca a revisão nova em até 20 s." }
```
- `NORMAL`: `opa build -b <dir> --signing-key … --revision <r> -o lab.tar.gz` (compila e assina; erro de compilação → 400).
- `SEM_COMPILAR`: `opa sign` + empacotamento pelo backend, sem compilar. Um erro de Rego chega ao OPA, que recusa a revisão.
- `ADULTERADO`: build assinado e, depois da assinatura, um arquivo é alterado dentro do `.tar.gz`. O OPA recusa (hash não confere).

### `GET /v1/bundle/status` → `Resultado<StatusBundle>`
`GET /v1/status` do OPA (plugin de status).
```jsonc
{ "revisaoAtiva": "r2-211933", "ultimaRequisicao": "…", "ultimoDownload": "…", "ultimaAtivacao": "…",
  "erros": [ { "codigo": "bundle_error", "mensagem": "…" } ],   // vazio quando a última tentativa deu certo
  "versaoOpa": "1.23.2" }
```

### `POST /v1/bundle/avaliar` → `Resultado<AvaliacaoBundle>`
Avalia `data.lab.bundle.loja` com um pedido de exemplo e `provenance=true`: mostra o resultado e **qual revisão** decidiu.
```jsonc
// request
{ "input": { "pedido": { "valor": 320, "itens": [ … ] }, "cliente": { "vip": false } } }
// dados
{ "resultado": { "frete_gratis": true, "desconto": 0, … }, "revisao": "r2-211933" }
```

### `GET /v1/bundle/espaco.tar.gz` → `.tar.gz` cru
O espaço de trabalho atual, sem assinatura. Serve para repetir na CLI os comandos do terminal.

## Testes de política — `/v1/testes` (módulo 6)

### `POST /v1/testes/executar` → `Resultado<ResultadoTestes>`
`opa test --format json <dir>` e `opa test --coverage --format json <dir>`.
```jsonc
{ "passou": true, "total": 9, "falhas": 0,
  "testes": [ { "pacote": "lab.bundle.loja_test", "nome": "test_frete_gratis_acima_do_minimo", "ok": true, "duracaoMs": 0.4, "falha": null } ],
  "cobertura": { "percentual": 91.3, "arquivos": [ { "arquivo": "lab/bundle/loja.rego", "percentual": 88.2, "naoCobertas": [31, 32] } ] } }
```

### `POST /v1/testes/check` → `Resultado<SaidaProcesso>`
`opa check --strict <dir>`.
```jsonc
{ "ok": false, "codigoSaida": 1, "saida": "1 error occurred: lab/bundle/loja.rego:12: rego_compile_error: …" }
```

### `POST /v1/testes/fmt` → `Resultado<Formatacao>`
`opa fmt --list <dir>` diz quais arquivos mudariam; para cada um, `opa fmt <arquivo>` dá o texto formatado e o
backend calcula o diff de linhas (o `--diff` do OPA é colorido, palavra a palavra). `ok = true` quando nada
precisa mudar; `erro` traz a saída do `opa fmt` quando um arquivo nem compila.
```jsonc
{ "ok": false, "erro": null,
  "arquivos": [ { "arquivo": "lab/bundle/loja.rego",
                  "diff": [ { "tipo": " ", "numero": 10, "texto": "" },
                            { "tipo": "-", "numero": 11, "texto": "frete_gratis   if    input.cliente.vip" },
                            { "tipo": "+", "numero": 11, "texto": "frete_gratis if input.cliente.vip" },
                            { "tipo": "…", "numero": null, "texto": "" } ] } ] }
// tipo: " " contexto | "-" sai | "+" entra | "…" trecho igual omitido
```

---

## Decision logs — `/v1/decisoes` (módulo 8)

### `GET /v1/decisoes` → `Resultado<Decisoes>`
```jsonc
{ "mascaramentoAtivo": false, "total": 42,
  "decisoes": [ { "decisionId": "7c1e…", "quando": "…", "caminho": "lab/api/decisao", "revisoes": { "lab": "r2-211933" },
                  "input": { … }, "resultado": { … }, "removidos": ["/input/senha"], "metricas": { … } } ] }
// removidos: o que o OPA apagou (campo "erased" do decision log)
```

### `PUT /v1/decisoes/mascaramento` → `Resultado<Mascaramento>`
Liga ou desliga `system.log.mask` (`PUT /v1/data/lab/dados/log`).
```jsonc
// request
{ "ativo": true }
// dados
{ "ativo": true }
```

---

## Filtros de dados — `/v1/filtros` (módulo 9)

### `GET /v1/filtros/politica` → `Resultado<PoliticaFiltros>`
Texto atual de `lab-filtros` no OPA e o original (para restaurar).
```jsonc
{ "politica": "package lab.filtros\n…", "original": "# \"Quais pedidos o usuário pode ver?\"…" }
```

### `POST /v1/filtros/compilar` → `Resultado<Filtro>`
Grava a política, se enviada (`PUT /v1/policies/lab-filtros`), chama `POST /v1/compile` com
`unknowns: ["input.pedido"]`, traduz as consultas residuais para `WHERE` e `Predicate`, pede também o SQL
nativo do OPA (`POST /v1/compile/lab/filtros/allow`, `Accept: application/vnd.opa.sql.postgresql+json`) e
confere com decisões individuais (`POST /v1/data/lab/filtros/allow` para cada pedido).
```jsonc
// request
{ "usuario": "bruno", "politica": null }
// dados
{ "usuario": "bruno",
  "consultas": [ [ "input.pedido.departamento = \"vendas\"" ], [ "input.pedido.dono = \"bruno\"" ] ],
  "where": "WHERE (pedidos.departamento = 'vendas') OR (pedidos.dono = 'bruno')",
  "sqlNativo": "WHERE (pedidos.departamento = E'vendas' OR pedidos.dono = E'bruno')",
  "aviso": null,   // texto quando há expressão que o tradutor não conhece (ex.: startswith): "where" vem null
  "residual": { /* resposta crua do /v1/compile */ },
  "pedidos": [ { "id": "101", "dono": "carla", "departamento": "vendas", "valor": 250.0, "status": "pago", "peloFiltro": true, "individual": true } ],
  "confere": true }
```

---

## ReBAC com OpenFGA — `/v1/openfga` (módulo 10)

### `GET /v1/openfga` → `Resultado<EstadoOpenFga>`
```jsonc
{ "storeId": "01JF…", "modeloId": "01JF…", "dsl": "model\n  schema 1.1\n…",
  "tuplas": [ { "user": "user:ana", "relation": "owner", "object": "folder:loja" } ] }
```

### `POST /v1/openfga/tuplas` e `POST /v1/openfga/tuplas/remover` → `Resultado<EstadoOpenFga>`
`POST /stores/{id}/write` com `writes` ou `deletes`.
```jsonc
{ "user": "user:carla", "relation": "viewer", "object": "folder:financeiro" }
```

### `POST /v1/openfga/check` → `Resultado<CheckFga>`
```jsonc
// request
{ "user": "user:carla", "relation": "viewer", "object": "document:balanco" }
// dados
{ "permitido": true }
```

### `POST /v1/openfga/list-objects` → `Resultado<ListaFga>`
```jsonc
// request
{ "user": "user:carla", "relation": "viewer", "type": "document" }
// dados
{ "itens": ["document:balanco", "document:catalogo"] }
```

### `POST /v1/openfga/list-users` → `Resultado<ListaFga>`
```jsonc
// request
{ "object": "document:balanco", "relation": "viewer", "userType": "user" }
// dados
{ "itens": ["user:ana", "user:carla"] }
```

### `POST /v1/openfga/expand` → `Resultado<ExpansaoFga>`
```jsonc
// request
{ "relation": "viewer", "object": "document:balanco" }
// dados
{ "arvore": { /* resposta crua do /expand */ }, "linhas": ["document:balanco#viewer", "  ∪ usuários diretos: —", "  ∪ document:balanco#editor", "…"] }
```

---

## Console — `/v1/console` (módulo 11)

### `POST /v1/console` → `Resultado<Console>`
Chamada livre ao OPA ou ao OpenFGA. `{store}` no caminho vira o id do store `lab`.
```jsonc
// request
{ "alvo": "OPA", "metodo": "GET", "caminho": "/v1/data/lab?pretty=true", "corpo": null }
// dados
{ "status": 200, "resposta": { "result": { … } }, "erro": null }
```
Bloqueados (400, com a alternativa): `PUT`, `PATCH` e `DELETE` em `/v1/data` (raiz), `DELETE /v1/policies/<id>`
fora dos prefixos `lab-` e `teste-`, `DELETE /stores/<id do store lab>` (use **Recriar**). Caminhos do OPA
começam com `/v1/` ou `/health`; os do OpenFGA, com `/stores` ou `/healthz`.
