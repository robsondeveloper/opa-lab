# OPA Lab

Laboratório didático para aprender **[Open Policy Agent](https://www.openpolicyagent.org/)** (OPA) e
**[OpenFGA](https://openfga.dev/)** na prática: um sistema web em que cada tela exercita um recurso de
autorização e **mostra as chamadas exatas** feitas ao OPA e ao OpenFGA (`POST /v1/data/...`,
`POST /stores/{id}/check`), o **comando equivalente** (`curl`, `opa`, `fga`), quem fez a chamada e quanto
tempo levou.

| Camada | Tecnologia |
|---|---|
| Motor de políticas | OPA 1.23.2 (`openpolicyagent/opa:1.23.2-debug` no servidor, binário da `-static` no backend), linguagem Rego v1 |
| Autorização por relacionamentos | OpenFGA v1.23.1 (`openfga/openfga:v1.23.1`), armazenamento em memória; CLI `openfga/cli:v0.9.0` |
| Backend | Java 25 + Quarkus 4.0.2 (APIs do OPA e do OpenFGA chamadas com o `HttpClient` do JDK, sem SDK); mini-emissor de JWT (jose4j), servidor de bundles e receptor de decision logs |
| Frontend | Angular 22 (standalone, signals, zoneless) servido por nginx |
| Infra | Docker Compose |

## O que é o OPA?

O **Open Policy Agent** é um motor de políticas de propósito geral, de código aberto (licença Apache 2.0)
e projeto **graduado** da CNCF. A aplicação pergunta *"pode?"* enviando um JSON (`input`), e o OPA
responde avaliando políticas escritas em **Rego**, uma linguagem declarativa de consultas sobre documentos
JSON. A decisão sai do código da aplicação e vira código versionado, testado e distribuído como qualquer
outro artefato. Em agosto de 2025 os criadores do OPA foram contratados pela Apple, mas o projeto continua
sob governança da CNCF, com a mesma lista de mantenedores.

O **OpenFGA** é o contraponto: um servidor de autorização baseado em **relacionamentos** (ReBAC),
inspirado no Zanzibar do Google, também Apache 2.0 e projeto CNCF (*incubating*). Em vez de regras, ele
guarda *tuplas* (`user:ana é owner de folder:loja`) e responde perguntas como "quem pode ver isto?".

Ideias centrais que o laboratório explora:

- **Desacoplar decisão de execução** → a aplicação aplica (*enforce*), o OPA decide.
- **Tudo é documento** → `input` (a pergunta), `data` (políticas e dados carregados) e a resposta são JSON.
- **Rego é declarativo** → regras são consultas. Uma regra que não casa é **indefinida**, não `false`; por
  isso as políticas do lab declaram `default allow := false`.
- **Políticas são código** → `opa test` com cobertura, `opa check --strict`, `opa fmt`, revisão em PR.
- **Distribuição por bundles** → o OPA puxa pacotes versionados e **assinados**, e reporta status e
  decisões (decision logs, com mascaramento).
- **RBAC × ABAC × ReBAC** → papéis (do JWT), atributos (dono, horário, departamento) e relacionamentos
  (OpenFGA).

## Estrutura

```
opa-lab/
├── backend/                  # Quarkus 4 (Java 25)
│   └── src/main/resources/
│       ├── politicas/        # lab-rego, lab-api, lab-jwt, lab-filtros (enviadas por PUT /v1/policies)
│       ├── bundle/           # o bundle "lab": regras da loja, dados, testes e system.log.mask
│       ├── dados/dados.json  # data.lab.dados (departamentos, horário, pedidos), enviado por push
│       ├── openfga/          # modelo (DSL e JSON) e tuplas de exemplo
│       └── chaves/           # par de chaves de assinatura do bundle (só para estudo)
├── frontend/                 # Angular 22
├── opa/config.yaml           # configuração comentada do OPA (bundles, chave, decision logs, status)
├── opa/bundle-publica.pem    # a mesma chave pública que está no config.yaml
├── openfga/README.md         # variáveis do OpenFGA e como converter o modelo
├── docs/API.md               # contrato da API REST do backend
├── e2e/                      # Playwright: critérios de aceite pela interface
├── docker-compose.yml
└── docker-compose.dev.yml    # override para rodar backend e frontend na máquina
```

## Como rodar

Pré-requisito: Docker com Compose. Não é preciso ter Java, Maven, Node ou o binário `opa` instalados: o
build acontece dentro dos containers.

```bash
docker compose up -d --build
```

| Serviço | Endereço | Porta padrão evitada |
|---|---|---|
| Frontend | http://localhost:24500 | 4200 |
| Backend (API) | http://localhost:28380/v1 | 8080 |
| Swagger UI | http://localhost:28380/q/swagger-ui | — |
| Health check | http://localhost:28380/q/health | — |
| OPA (API REST, sem UI) | http://localhost:28181/v1/data | 8181 |
| OpenFGA (API HTTP) | http://localhost:38082/stores | 8080 |

As portas são publicadas apenas em `127.0.0.1`, ou seja, só esta máquina acessa. O gRPC do OpenFGA (8081)
não é publicado. Containers usam o prefixo `opa-lab`; o lab não usa volumes.

### O que acontece na primeira subida

1. O **OpenFGA** sobe vazio, em memória.
2. O **backend** monta e assina com `opa build` a revisão inicial do bundle `lab` e passa a servi-la em
   `GET /v1/opa/bundles/lab.tar.gz` (só então fica `healthy`).
3. O **OPA** sobe, baixa o bundle, confere a assinatura e o ativa: o healthcheck usa `/health?bundles`,
   então ele só fica `healthy` com política carregada. Daí em diante, consulta o bundle a cada 10 a 20 s,
   envia decision logs a cada 5 a 10 s e reporta status ao backend.
4. O backend **prepara o lab** (idempotente; o botão **Preparar** da tela Início refaz): políticas
   `lab-rego`, `lab-api`, `lab-jwt` e `lab-filtros`, documento `data.lab.dados`, configuração
   `data.lab.config` (URL da JWKS, issuer, audiência), o store `lab` no OpenFGA com o modelo e as tuplas.

Em cerca de 20 segundos a tela inicial mostra **ativo**. Se você reiniciar **só o OpenFGA**
(`docker compose restart openfga`), o store some (ele roda em memória): o badge fica **degradado** e o
**Preparar** recria tudo. O mesmo vale para o OPA: reiniciado, ele baixa o bundle sozinho, mas perde o
que foi enviado pela API (as políticas `lab-*` e os documentos `data.lab.*`), e o badge também fica
**degradado** até o **Preparar**. É a diferença entre os dois jeitos de carregar política: bundle se
recupera sozinho, push não.

Personas da loja (sem senha: a identidade chega no `input` ou no JWT do mini-emissor):

| Usuário | Papel | Departamento |
|---|---|---|
| `ana` | gerente | gerencia |
| `bruno` | vendedor | vendas |
| `carla` | cliente | — |

### CLI `opa` e `fga`

O OPA não tem UI nem autenticação no lab: a API REST é a interface. Qualquer comando do terminal da
aplicação pode ser colado no terminal da máquina:

```bash
curl -s 'http://localhost:28181/v1/data/lab?pretty=true'
curl -s -X POST http://localhost:28181/v1/data/lab/api/decisao \
  -d '{"input":{"metodo":"GET","caminho":["pedidos","101"],"usuario":{"nome":"carla","papeis":["cliente"]},"hora":10}}'
curl -s http://localhost:28181/v1/status
```

O binário `opa` está no container (a variante `-debug` tem shell) e em qualquer `docker run` da imagem:

```bash
docker exec -it opa-lab-opa sh
opa version
cat /config/config.yaml

# a suíte de testes do bundle, com cobertura, direto do código-fonte
docker run --rm -v "$PWD/backend/src/main/resources/bundle:/w/bundle" -w /w \
  openpolicyagent/opa:1.23.2 test -v --coverage bundle
```

Para o OpenFGA, a CLI `fga` roda na rede do compose (o terminal mostra o id do store):

```bash
docker run --rm --network opa-lab_default openfga/cli:v0.9.0 store list --api-url http://openfga:38082
docker run --rm --network opa-lab_default openfga/cli:v0.9.0 query check \
  --api-url http://openfga:38082 --store-id <id> user:carla viewer document:catalogo
```

### Parar

```bash
docker compose down        # para os containers; na próxima subida o backend publica o bundle e prepara tudo
docker compose down -v     # o mesmo (o lab não tem volumes), mais as redes
```

Tudo o que você editou (políticas, bundle, tuplas, chaves do emissor) vive em memória e volta ao estado
original a cada subida. O botão **Recriar** da tela Início faz o mesmo sem reiniciar nada.

## Roteiro de estudo

Cada tela tem um roteiro **Experimente**, uma seção **Conceito** com a teoria e o painel **Terminal** com
tudo o que o backend enviou ao OPA (`opa>`), ao OpenFGA (`fga>`), rodou com o binário (`$`), emitiu no
mini-emissor (`jwt>`) ou recebeu do OPA por conta própria (`sse>`: downloads de bundle, decision logs e
status).

| # | Módulo | Recurso | Cenário | Operações principais |
|---|---|---|---|---|
| 1 | Início | `/health?bundles` | Estado do OPA e do OpenFGA, políticas carregadas, revisão do bundle, preparar e recriar | `GET /health?bundles`, `GET /v1/policies`, `GET /v1/status`, `GET /stores` |
| 2 | Primeiros passos em Rego | `data.lab.rego` | Editar regras e input e ver permitido, negado e **indefinido**; `some`, `every`, `contains` | `PUT /v1/policies/lab-rego`, `POST /v1/data/lab/rego/allow?explain=full&metrics=true`, `opa eval` |
| 3 | Políticas de API (RBAC e ABAC) | `data.lab.api.decisao` | A loja pergunta se `GET`/`DELETE /pedidos/{id}` é permitido: papel, dono, departamento e horário, com motivos | `POST /v1/data/lab/api/decisao`, `?explain=full`, `?provenance=true` |
| 4 | JWT e identidade | `data.lab.jwt.decisao` | Token do mini-emissor validado pelo OPA (JWKS por `http.send` com cache); expirado, `aud` errado, assinatura adulterada, rotação de chave | `io.jwt.decode_verify`, `http.send`, `GET /v1/emissor/jwks.json` |
| 5 | Dados externos | `data.lab.dados` | O departamento de bruno por quatro fontes: push, bundle, `http.send` sem e com cache | `PUT /v1/data/lab/dados/...`, `GET /v1/data/lab`, `http.send` |
| 6 | Testes de política | `opa test --coverage` | Suíte do bundle, cobertura por linha, teste quebrado, lint e formatação | `opa test`, `opa check --strict`, `opa fmt` |
| 7 | Bundles e distribuição | `/v1/opa/bundles/lab.tar.gz` | Publicar revisões assinadas e ver o OPA ativá-las; revisão inválida e adulterada recusadas | `opa build --signing-key`, `GET /v1/status`, `?provenance=true` |
| 8 | Decision logs e explicação | `POST /v1/opa/logs` | Decisões chegando em lote, máscara de `senha` e `cartao`, trace de uma negação | `system.log.mask`, `system.log.drop`, `?explain=full` |
| 9 | Filtros de dados | `POST /v1/compile` | "Quais pedidos o usuário pode ver?" como `WHERE`, sem avaliar pedido por pedido | `POST /v1/compile` (unknowns), alvo SQL nativo do OPA |
| 10 | ReBAC com OpenFGA | `/stores/{id}/check` | Pastas e documentos com `owner`, `editor`, `viewer` e herança pela pasta | `write`, `check`, `list-objects`, `list-users`, `expand` |
| 11 | Console | `/v1/*` · `/stores/*` | Chamada livre ao OPA ou ao OpenFGA, com bloqueios | qualquer caminho permitido |

Objetos criados pelo lab:

| Objeto | Para quê |
|---|---|
| Políticas `lab-rego`, `lab-api`, `lab-jwt`, `lab-filtros` (`PUT /v1/policies`) | Módulos 2, 3, 4 e 9 |
| Documento `data.lab.dados` (departamentos, horário, pedidos, máscara) | Dados por push (módulos 3, 5, 8 e 9) |
| Documento `data.lab.config` (JWKS, issuer, audiência, URL do serviço de RH) | Configuração que as políticas leem; o preparar mantém sincronizada |
| Bundle `lab` (raízes `lab/bundle` e `system/log`): regras da loja, dados, testes e `system.log.mask`/`drop` | Testes, distribuição, assinatura e mascaramento |
| Par de chaves RSA do emissor (`kid` rotacionável, em memória) | JWTs de teste |
| Store `lab` no OpenFGA, modelo `user`/`folder`/`document` e 7 tuplas | Módulo 10 |

Sugestões para observar:

- **Indefinido ≠ falso**: apague o `default allow := false` no módulo 2 e avalie um input que nenhuma regra
  aceita. A resposta do OPA vem **sem** `result`.
- **Motivos**: no módulo 3, cada negação diz o porquê (dono, departamento, horário), não só `false`.
- **Cache da JWKS**: avalie um token, rotacione a chave do emissor e avalie um token novo: o OPA recusa o
  `kid` novo até o cache de 60 s vencer.
- **Frescor × latência**: no módulo 5, `http.send` sem cache demora ~80 ms (o serviço de RH é lento de
  propósito); push e bundle respondem em microssegundos, mas com dados que podem estar velhos.
- **Ativação atômica**: publique um bundle com erro de sintaxe sem compilar (módulo 7). O OPA baixa,
  recusa, reporta o erro em `/v1/status` e **continua** com a revisão anterior.
- **Prova de qual versão decidiu**: cada decision log (módulo 8) traz a revisão do bundle ativa.
- **O filtro confere**: no módulo 9, o `WHERE` aplicado à lista dá o mesmo resultado que perguntar ao OPA
  pedido a pedido.
- **Herança**: no módulo 10, dar `viewer` a carla em `folder:financeiro` libera `document:balanco`, sem
  nenhuma tupla no documento.

### Exercícios propostos

1. **Negação com precedência**: libere `vendedor` em `/pedidos/*` mas negue `/pedidos/*/estorno`, com uma
   regra `deny` que vence o `allow`.
2. **Multi-tenant**: inclua `tenant` no JWT e garanta que nenhuma decisão cruze tenants, com teste.
3. **Rego v0 → v1**: pegue uma política antiga (sem `if`/`contains`), confira que o OPA 1.x a recusa e
   migre com `opa fmt --v0-v1` (formata Rego v0 para valer em v0 e v1); `opa check --v0-v1` confirma.
4. **OPA como sidecar**: rode um segundo OPA só com o bundle e meça a latência de decisão local × remota.
5. **Prévia do Kubernetes**: escreva uma política no estilo Gatekeeper que recuse Pods sem
   `resources.limits` (o input é um `AdmissionReview` de exemplo).
6. **Comparar com Cedar** (só leitura): reescreva a política do módulo 3 em Cedar no papel e discuta as
   diferenças.

## Desenvolvimento local (sem Docker para as aplicações)

Suba só o OPA e o OpenFGA. O override faz o nome `backend`, que o OPA usa para buscar o bundle, a JWKS e
enviar os logs, apontar para a sua máquina:

```bash
docker compose -f docker-compose.yml -f docker-compose.dev.yml up -d opa openfga
```

O OPA só fica `healthy` quando o backend estiver no ar servindo o bundle.

**Backend** (JDK 25):

```bash
cd backend
./mvnw quarkus:dev        # http://localhost:28380 — usa o OPA em localhost:28181 e o OpenFGA em localhost:38082
```

Os módulos 2, 6 e 7 usam o binário `opa` (padrão `/usr/local/bin/opa`, como no container). Na máquina,
instale o OPA 1.23.2 ou aponte `LAB_OPA_BINARIO` para ele; sem o binário, essas telas explicam o que falta.

> O Quarkus 4.0.2 vem do Maven Central. Se o seu `~/.m2/settings.xml` redireciona tudo para um
> repositório corporativo que ainda não tem essa versão, o build local falha. Nesse caso, use o build
> via Docker (`docker compose build backend`) ou peça a inclusão do Quarkus 4 no repositório.

**Testes** do backend (`@QuarkusTest`, sem mocks, contra o OPA e o OpenFGA reais do compose). O OPA precisa
alcançar o backend dos testes pelo nome `backend`, então pare o do compose e rode os testes na mesma rede,
com esse alias. O estágio `teste` do Dockerfile é a imagem `maven:3.9-eclipse-temurin-25` com o binário
`opa` copiado da `-static`:

```bash
docker compose up -d --build
docker compose stop backend
docker build --target teste -t opa-lab-backend-teste backend
docker run --rm --network opa-lab_default --network-alias backend \
  -v "$PWD/backend:/src:ro" -v "$HOME/.m2:/root/.m2" \
  -e OPA_URL=http://opa:28181 -e OPENFGA_URL=http://openfga:38082 \
  -e LAB_BACKEND_URL_INTERNA=http://backend:28380 \
  opa-lab-backend-teste sh -c 'cp -r /src /work/b && cd /work/b && mvn -B test -Dquarkus.http.test-port=28380'
docker compose start backend
```

Os testes criam objetos com prefixo `teste-` e os removem. O `BundleResourceTest` publica revisões e
espera o OPA ativá-las (cerca de 1 minuto).

**Frontend** (Node 22.22+ ou 24.15+):

```bash
cd frontend
npm install
npm start                 # http://localhost:24501 — /v1 é encaminhado para localhost:28380
npm test                  # Vitest: formatos, terminal, lógica das telas e axe-core em todas as rotas
```

O `src/app/testes/respostas-api.ts` tem respostas reais do backend, tipadas com `modelos.ts`: se um DTO
mudar, o arquivo deixa de compilar. Para regravar, suba o lab e chame os mesmos endpoints.

**E2E** (Playwright, no host, contra o lab no ar; um teste por critério de aceite e axe com contraste em
todas as telas):

```bash
cd e2e
npm install
npx playwright install chromium
npm test                  # ~1 min; npm run relatorio abre o relatório HTML
```

## Configuração do OPA e do OpenFGA

O arquivo [`opa/config.yaml`](opa/config.yaml) é comentado bloco a bloco. Destaques:

- `services.lab.url: http://backend:28380/v1/opa`: o backend é o servidor de bundles, o receptor de
  decision logs e o de status (endereço da rede do compose, não `localhost`).
- `bundles.lab`: polling de 10 a 20 s e `signing.keyid: lab-bundle`. Bundle sem assinatura válida é
  recusado.
- `keys.lab-bundle`: a chave pública RS256 (a privada fica em `backend/src/main/resources/chaves/`).
- `decision_logs`: lotes a cada 5 a 10 s para `/v1/opa/logs`; a máscara e o descarte são regras Rego do
  próprio bundle (`system.log.mask` e `system.log.drop`).
- `status`: o OPA reporta cada ativação (e cada recusa) de bundle ao backend, que repassa à tela por SSE.
- No `docker-compose.yml`: `--addr :28181` (o padrão é só `localhost` na 8181), `--authentication=off`
  (de propósito) e healthcheck com `/health?bundles`, feito pelo próprio binário (`opa eval` com
  `http.send`), porque a imagem `-debug` não tem `wget` nem `curl`.

O OpenFGA é configurado só por variáveis de ambiente (`memory`, HTTP na 38082, playground e autenticação
desligados); veja [`openfga/README.md`](openfga/README.md). A imagem é *distroless* (sem shell): o serviço
fica sem healthcheck, e o backend confere o store a cada `saude`.

## Observações de segurança

Este é um ambiente de estudo e faz de propósito várias coisas que **nunca** se fazem em produção:

- O OPA roda com `--authentication=off`: qualquer processo que alcance a porta troca políticas e dados.
  Em produção: `--authentication=token --authorization=basic` com uma política `system.authz`, e o OPA perto
  da aplicação (sidecar ou daemon local) para latência e disponibilidade.
- O OpenFGA roda **sem autenticação e em memória**. Em produção: PostgreSQL ou MySQL e *preshared key* ou
  OIDC.
- O **par de chaves de assinatura do bundle está no repositório** e o servidor de bundles não exige
  autenticação. Em produção, a chave privada fica no pipeline de CI (ou num KMS/OpenBao) e os bundles vêm de
  um repositório confiável (S3, OCI).
- O **mini-emissor** emite tokens com qualquer papel para quem pedir, e as chaves vivem em memória. Em
  produção, os tokens vêm de um IdP real (Keycloak) por HTTPS.
- **TLS desligado** entre todos os serviços. As portas só são publicadas em `127.0.0.1`: não exponha este
  compose na rede.
- Decision logs carregam o `input` inteiro. O lab mostra a máscara ligando e desligando; em produção, defina
  a máscara antes de ligar o envio e mande os logs para um destino com controle de acesso (SIEM).
- O console repassa quase tudo, mas bloqueia o que derrubaria o lab: apagar ou sobrescrever todo `data`,
  apagar políticas fora de `lab-`/`teste-`, apagar o store `lab` e caminhos fora de `/v1` e `/health` (OPA)
  ou `/stores` e `/healthz` (OpenFGA). No terminal, valores sensíveis (tokens, senhas, cartões) aparecem
  mascarados (`eyJh••••`).
