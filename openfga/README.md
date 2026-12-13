# OpenFGA do laboratório

O OpenFGA roda **em memória** (`OPENFGA_DATASTORE_ENGINE=memory`): um restart apaga stores, modelos e
tuplas. O backend detecta (badge `DEGRADADO`) e o **Preparar** recria tudo.

| Arquivo | Conteúdo |
|---|---|
| `backend/src/main/resources/openfga/model.fga` | Modelo de autorização em DSL (o que a tela mostra) |
| `backend/src/main/resources/openfga/model.json` | O mesmo modelo em JSON, que a API `POST /stores/{id}/authorization-models` recebe |

O teste `ModeloOpenFgaTest` converte o DSL com a biblioteca `dev.openfga:openfga-language` e garante
que os dois arquivos dizem a mesma coisa. Para converter na mão:

```bash
docker run --rm -v "$PWD/backend/src/main/resources/openfga:/m" openfga/cli:v0.9.0 \
  model transform --file /m/model.fga
```

Variáveis usadas no `docker-compose.yml`:

| Variável | Valor | Por quê |
|---|---|---|
| `OPENFGA_DATASTORE_ENGINE` | `memory` | Sem banco: o lab é descartável |
| `OPENFGA_HTTP_ADDR` | `0.0.0.0:38082` | Mesma porta dentro e fora (a CLI usa `http://openfga:38082` na rede do compose) |
| `OPENFGA_GRPC_ADDR` | `0.0.0.0:8081` | gRPC só na rede interna (o lab usa a API HTTP) |
| `OPENFGA_PLAYGROUND_ENABLED` | `false` | O playground precisa de outra porta e de acesso à internet |
| `OPENFGA_AUTHN_METHOD` | `none` | Sem autenticação (em produção: `preshared` ou `oidc`) |
| `OPENFGA_LOG_FORMAT` | `text` | Logs legíveis no `docker compose logs openfga` |

A imagem oficial é *distroless* (sem shell, sem `curl`, sem `grpc_health_probe`): o serviço fica **sem
healthcheck** no compose, e quem o verifica é o backend.
