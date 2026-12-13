// Respostas reais do backend, gravadas com o lab no ar (ver README, "Testes do frontend").
// Tipadas com modelos.ts: se um DTO mudar, este arquivo deixa de compilar.
import { AvaliacaoBundle, AvaliacaoRego, CenarioApi, Chamada, ChavesEmissor, CheckFga, ComparacaoFontes, Console, Credenciais, DadosLab, DecisaoApi, DecisaoJwt, Decisoes, EstadoBundle, EstadoOpenFga, ExpansaoFga, Filtro, Formatacao, PoliticaFiltros, PoliticaRego, Preparacao, ResultadoTestes, SaidaProcesso, Saude, Status, TokenEmitido } from '../core/api/modelos';

const getSistemaSaude: Saude = {
  "estado": "ATIVO",
  "versao": "1.23.2",
  "latenciaMs": 2.8,
  "detalhe": "OPA com o bundle ativo e as políticas do lab; store lab no OpenFGA"
};

const getSistemaStatus: Status = {
  "opa": {
    "versao": "1.23.2",
    "saudavel": true,
    "bundle": {
      "revisaoAtiva": "r1-223728",
      "revisaoPublicada": "r1-223728",
      "ultimaAtivacao": "2026-12-13T02:37:30.547192175Z",
      "erros": []
    },
    "politicas": [
      {
        "id": "lab-api",
        "linhas": 122
      },
      {
        "id": "lab-filtros",
        "linhas": 22
      },
      {
        "id": "lab-jwt",
        "linhas": 107
      },
      {
        "id": "lab-rego",
        "linhas": 28
      },
      {
        "id": "lab/lab/bundle/loja.rego",
        "linhas": 38
      },
      {
        "id": "lab/lab/bundle/loja_test.rego",
        "linhas": 46
      },
      {
        "id": "lab/system/log/mask.rego",
        "linhas": 12
      },
      {
        "id": "lab/system/log/mask_test.rego",
        "linhas": 19
      }
    ],
    "config": {
      "bundles": {
        "lab": {
          "persist": false,
          "polling": {
            "max_delay_seconds": 20,
            "min_delay_seconds": 10
          },
          "resource": "bundles/lab.tar.gz",
          "service": "lab",
          "signing": {
            "keyid": "lab-bundle"
          }
        }
      },
      "decision_logs": {
        "console": false,
        "reporting": {
          "max_delay_seconds": 10,
          "min_delay_seconds": 5
        },
        "resource": "/logs",
        "service": "lab"
      },
      "default_authorization_decision": "/system/authz/allow",
      "default_decision": "/system/main",
      "keys": {
        "lab-bundle": {
          "algorithm": "RS256"
        }
      },
      "labels": {
        "ambiente": "estudo",
        "app": "opa-lab",
        "id": "b1423069-637e-4098-a732-8f1be689530f",
        "version": "1.23.2"
      },
      "services": {
        "lab": {
          "response_header_timeout_seconds": 10,
          "url": "http://backend:28380/v1/opa"
        }
      },
      "status": {
        "service": "lab"
      }
    }
  },
  "openfga": {
    "disponivel": true,
    "storeId": "01M9PKMDMH8M3YPDDE39SQVAXR",
    "modeloId": "01M9PKMDMNX88WG07EJDAPK1BY",
    "tuplas": 8
  },
  "emissor": {
    "kidAtual": "lab-20261212-7841-1",
    "chaves": 1,
    "issuer": "http://backend:28380/v1/emissor"
  },
  "decisoesRecebidas": 40
};

const getSistemaCredenciais: Credenciais = {
  "enderecos": [
    {
      "nome": "Frontend do lab",
      "url": "http://localhost:24500"
    },
    {
      "nome": "API REST do OPA",
      "url": "http://localhost:28181/v1/data"
    },
    {
      "nome": "Saúde do OPA (com bundles)",
      "url": "http://localhost:28181/health?bundles"
    },
    {
      "nome": "API HTTP do OpenFGA",
      "url": "http://localhost:38082/stores"
    },
    {
      "nome": "JWKS do mini-emissor",
      "url": "http://localhost:28380/v1/emissor/jwks.json"
    },
    {
      "nome": "Bundle publicado",
      "url": "http://localhost:28380/v1/opa/bundles/lab.tar.gz"
    },
    {
      "nome": "Swagger UI do backend",
      "url": "http://localhost:28380/q/swagger-ui"
    }
  ],
  "personas": [
    {
      "usuario": "ana",
      "papeis": [
        "gerente"
      ],
      "departamento": "gerencia",
      "descricao": "Gerente: lê e cancela qualquer pedido, a qualquer hora"
    },
    {
      "usuario": "bruno",
      "papeis": [
        "vendedor"
      ],
      "departamento": "vendas",
      "descricao": "Vendedor: lê os pedidos do seu departamento e cancela só no horário comercial"
    },
    {
      "usuario": "carla",
      "papeis": [
        "cliente"
      ],
      "departamento": null,
      "descricao": "Cliente: lê só os próprios pedidos e cria novos"
    }
  ],
  "comandos": [
    "curl -s http://localhost:28181/v1/policies | jq '.result[].id'",
    "curl -s -X POST http://localhost:28181/v1/data/lab/api/decisao -d '{\"input\":{\"metodo\":\"GET\",\"caminho\":[\"pedidos\",\"101\"],\"usuario\":{\"nome\":\"carla\",\"papeis\":[\"cliente\"]},\"hora\":10}}' | jq",
    "docker exec -it opa-lab-opa sh",
    "docker run --rm -v \"$PWD/backend/src/main/resources/bundle:/b\" openpolicyagent/opa:1.23.2 test -v /b",
    "docker run --rm --network opa-lab_default openfga/cli:v0.9.0 query check --store-id 01M9PKMDMH8M3YPDDE39SQVAXR user:carla viewer document:catalogo --api-url http://openfga:38082",
    "curl -sN http://localhost:28380/v1/opa/eventos"
  ]
};

const postSistemaPreparar: Preparacao = {
  "passos": [
    {
      "descricao": "Política lab-rego (PUT /v1/policies/lab-rego)",
      "situacao": "JA_EXISTIA"
    },
    {
      "descricao": "Política lab-api (PUT /v1/policies/lab-api)",
      "situacao": "JA_EXISTIA"
    },
    {
      "descricao": "Política lab-jwt (PUT /v1/policies/lab-jwt)",
      "situacao": "JA_EXISTIA"
    },
    {
      "descricao": "Política lab-filtros (PUT /v1/policies/lab-filtros)",
      "situacao": "JA_EXISTIA"
    },
    {
      "descricao": "Documento data.lab.dados (departamentos, horário, pedidos, máscara dos logs)",
      "situacao": "JA_EXISTIA"
    },
    {
      "descricao": "Documento data.lab.config (JWKS do emissor e serviço de departamentos)",
      "situacao": "JA_EXISTIA"
    },
    {
      "descricao": "Bundle lab publicado (revisão r1-223728, raízes lab/bundle e system/log)",
      "situacao": "JA_EXISTIA"
    },
    {
      "descricao": "Store lab no OpenFGA (em memória)",
      "situacao": "JA_EXISTIA"
    },
    {
      "descricao": "Modelo de autorização (user, folder, document)",
      "situacao": "JA_EXISTIA"
    },
    {
      "descricao": "7 tuplas de exemplo (pastas loja e financeiro, documentos balanco, relatorio e catalogo)",
      "situacao": "JA_EXISTIA"
    }
  ]
};

const getRegoPolitica: PoliticaRego = {
  "politica": "# Primeiros passos em Rego (v1). Edite à vontade e clique em Avaliar.\n# O pacote define o caminho: estas regras viram data.lab.rego.<regra>.\npackage lab.rego\n\n# Sem esta linha, um input que não casa com nenhuma regra deixa \"allow\" INDEFINIDO (não false).\ndefault allow := false\n\n# Gerente pode tudo\nallow if input.usuario.papel == \"gerente\"\n\n# Vendedor só lê (as duas condições precisam valer: é um E lógico)\nallow if {\n\tinput.usuario.papel == \"vendedor\"\n\tinput.acao == \"ler\"\n}\n\n# Regra parcial (contains): um conjunto com cada item sem estoque\nsem_estoque contains item.sku if {\n\tsome item in input.pedido.itens\n\titem.quantidade > item.disponivel\n}\n\n# every: verdadeiro só se TODOS os itens tiverem estoque\nestoque_ok if {\n\tevery item in input.pedido.itens {\n\t\titem.disponivel >= item.quantidade\n\t}\n}\n",
  "original": "# Primeiros passos em Rego (v1). Edite à vontade e clique em Avaliar.\n# O pacote define o caminho: estas regras viram data.lab.rego.<regra>.\npackage lab.rego\n\n# Sem esta linha, um input que não casa com nenhuma regra deixa \"allow\" INDEFINIDO (não false).\ndefault allow := false\n\n# Gerente pode tudo\nallow if input.usuario.papel == \"gerente\"\n\n# Vendedor só lê (as duas condições precisam valer: é um E lógico)\nallow if {\n\tinput.usuario.papel == \"vendedor\"\n\tinput.acao == \"ler\"\n}\n\n# Regra parcial (contains): um conjunto com cada item sem estoque\nsem_estoque contains item.sku if {\n\tsome item in input.pedido.itens\n\titem.quantidade > item.disponivel\n}\n\n# every: verdadeiro só se TODOS os itens tiverem estoque\nestoque_ok if {\n\tevery item in input.pedido.itens {\n\t\titem.disponivel >= item.quantidade\n\t}\n}\n",
  "input": {
    "usuario": {
      "nome": "bruno",
      "papel": "vendedor"
    },
    "acao": "ler",
    "pedido": {
      "itens": [
        {
          "sku": "camiseta",
          "quantidade": 2,
          "disponivel": 10
        },
        {
          "sku": "caneca",
          "quantidade": 1,
          "disponivel": 0
        }
      ]
    }
  },
  "regra": "allow"
};

const postRegoAvaliar: AvaliacaoRego = {
  "estado": "PERMITIDO",
  "resultado": true,
  "explicacao": [
    "query:1         Enter data.lab.rego.allow = _",
    "query:1         | Eval data.lab.rego.allow = _",
    "query:1         | Index data.lab.rego.allow (matched 1 rule, early exit)",
    "lab-rego:12     | Enter data.lab.rego.allow",
    "lab-rego:13     | | Eval input.usuario.papel = \"vendedor\"",
    "lab-rego:14     | | Eval input.acao = \"ler\"",
    "lab-rego:12     | | Exit data.lab.rego.allow early",
    "query:1         | Exit data.lab.rego.allow = _",
    "query:1         Redo data.lab.rego.allow = _",
    "query:1         | Redo data.lab.rego.allow = _",
    "lab-rego:12     | Redo data.lab.rego.allow",
    "lab-rego:14     | | Redo input.acao = \"ler\"",
    "lab-rego:13     | | Redo input.usuario.papel = \"vendedor\""
  ],
  "metricas": {
    "counter_server_query_cache_hit": 0,
    "timer_rego_input_parse_ns": 47750,
    "timer_rego_query_compile_ns": 54209,
    "timer_rego_query_eval_ns": 35042,
    "timer_server_handler_ns": 209500
  },
  "cli": {
    "estado": "PERMITIDO",
    "resultado": true,
    "disponivel": true
  },
  "iguais": true
};

const getApiCenario: CenarioApi = {
  "personas": [
    {
      "usuario": "ana",
      "papeis": [
        "gerente"
      ],
      "departamento": "gerencia",
      "descricao": "Gerente: lê e cancela qualquer pedido, a qualquer hora"
    },
    {
      "usuario": "bruno",
      "papeis": [
        "vendedor"
      ],
      "departamento": "vendas",
      "descricao": "Vendedor: lê os pedidos do seu departamento e cancela só no horário comercial"
    },
    {
      "usuario": "carla",
      "papeis": [
        "cliente"
      ],
      "departamento": null,
      "descricao": "Cliente: lê só os próprios pedidos e cria novos"
    }
  ],
  "pedidos": [
    {
      "id": "101",
      "dono": "carla",
      "departamento": "vendas",
      "valor": 250.0,
      "status": "pago"
    },
    {
      "id": "102",
      "dono": "carla",
      "departamento": "suporte",
      "valor": 89.9,
      "status": "enviado"
    },
    {
      "id": "103",
      "dono": "diego",
      "departamento": "vendas",
      "valor": 1200.0,
      "status": "pago"
    },
    {
      "id": "104",
      "dono": "elisa",
      "departamento": "financeiro",
      "valor": 430.0,
      "status": "aberto"
    },
    {
      "id": "105",
      "dono": "bruno",
      "departamento": "suporte",
      "valor": 75.5,
      "status": "pago"
    },
    {
      "id": "106",
      "dono": "diego",
      "departamento": "financeiro",
      "valor": 980.0,
      "status": "cancelado"
    },
    {
      "id": "107",
      "dono": "carla",
      "departamento": "vendas",
      "valor": 42.0,
      "status": "aberto"
    },
    {
      "id": "108",
      "dono": "elisa",
      "departamento": "vendas",
      "valor": 310.0,
      "status": "enviado"
    }
  ],
  "departamentos": {
    "ana": "gerencia",
    "bruno": "vendas"
  },
  "horario": {
    "fim": 18,
    "inicio": 8
  }
};

const postApiDecisao: DecisaoApi = {
  "allow": false,
  "motivos": [
    "dono: o pedido 103 é de diego, não de carla"
  ],
  "input": {
    "metodo": "GET",
    "caminho": [
      "pedidos",
      "103"
    ],
    "usuario": {
      "nome": "carla",
      "papeis": [
        "cliente"
      ]
    },
    "hora": 10,
    "senha": "s3cr3ta-da-carla"
  },
  "decisionId": "f955e025-d993-4acb-864b-2e15b78dd717",
  "explicacao": [
    "query:1        Enter data.lab.api.decisao = _",
    "query:1        | Eval data.lab.api.decisao = _",
    "query:1        | Index data.lab.api.decisao (matched 1 rule)",
    "lab-api:93     | Enter data.lab.api.decisao",
    "lab-api:93     | | Eval __local139__ = data.lab.api.allow",
    "lab-api:93     | | Index data.lab.api.allow (matched 1 rule, early exit)",
    "lab-api:88     | | Enter data.lab.api.allow",
    "lab-api:89     | | | Eval data.lab.api.papel_permite",
    "lab-api:89     | | | Index data.lab.api.papel_permite (matched 1 rule, early exit)",
    "lab-api:36     | | | Enter data.lab.api.papel_permite",
    "lab-api:37     | | | | Eval papel = data.lab.api.papeis[__local3__]",
    "lab-api:37     | | | | Index data.lab.api.papeis (matched 1 rule)",
    "lab-api:12     | | | | Enter data.lab.api.papeis",
    "lab-api:12     | | | | | Eval papel = input.usuario.papeis[__local0__]",
    "lab-api:12     | | | | | Exit data.lab.api.papeis",
    "lab-api:12     | | | | Redo data.lab.api.papeis",
    "lab-api:12     | | | | | Redo papel = input.usuario.papeis[__local0__]",
    "lab-api:38     | | | | Eval __local116__ = input.metodo",
    "lab-api:38     | | | | Eval __local117__ = data.lab.api.permissoes[papel]",
    "lab-api:38     | | | | Index data.lab.api.permissoes (matched 1 rule, early exit)",
    "lab-api:30     | | | | Enter data.lab.api.permissoes",
    "lab-api:30     | | | | | Eval true",
    "lab-api:30     | | | | | Exit data.lab.api.permissoes early",
    "lab-api:38     | | | | Eval internal.member_2(__local116__, __local117__)",
    "lab-api:36     | | | | Exit data.lab.api.papel_permite early",
    "lab-api:90     | | | Eval __local138__ = data.lab.api.motivos",
    "lab-api:90     | | | Index data.lab.api.motivos (matched 4 rules)",
    "lab-api:55     | | | Enter data.lab.api.motivos",
    "lab-api:56     | | | | Eval not data.lab.api.papel_permite",
    "lab-api:56     | | | | Enter data.lab.api.papel_permite",
    "lab-api:56     | | | | | Eval data.lab.api.papel_permite",
    "lab-api:56     | | | | | Index data.lab.api.papel_permite (matched 1 rule, early exit)",
    "lab-api:56     | | | | | Exit data.lab.api.papel_permite",
    "lab-api:56     | | | | Redo data.lab.api.papel_permite",
    "lab-api:56     | | | | | Redo data.lab.api.papel_permite",
    "lab-api:56     | | | | Fail not data.lab.api.papel_permite",
    "lab-api:60     | | | Enter data.lab.api.motivos",
    "lab-api:61     | | | | Eval data.lab.api.pedido_id",
    "lab-api:61     | | | | Index data.lab.api.pedido_id (matched 1 rule)",
    "lab-api:17     | | | | Enter data.lab.api.pedido_id",
    "lab-api:18     | | | | | Eval __local110__ = input.caminho",
    "lab-api:18     | | | | | Eval count(__local110__, __local40__)",
    "lab-api:18     | | | | | Eval __local40__ = 2",
    "lab-api:19     | | | | | Eval input.caminho[0] = \"pedidos\"",
    "lab-api:17     | | | | | Eval __local82__ = input.caminho[1]",
    "lab-api:17     | | | | | Exit data.lab.api.pedido_id",
    "lab-api:62     | | | | Eval not data.lab.api.pedido",
    "lab-api:62     | | | | Enter data.lab.api.pedido",
    "lab-api:62     | | | | | Eval data.lab.api.pedido",
    "lab-api:62     | | | | | Index data.lab.api.pedido (matched 1 rule)",
    "lab-api:22     | | | | | Enter data.lab.api.pedido",
    "lab-api:22     | | | | | | Eval __local111__ = data.lab.api.pedido_id",
    "lab-api:22     | | | | | | Index data.lab.api.pedido_id (matched 1 rule)",
    "lab-api:22     | | | | | | Eval __local83__ = data.lab.dados.pedidos[__local111__]",
    "lab-api:22     | | | | | | Exit data.lab.api.pedido",
    "lab-api:62     | | | | | Exit data.lab.api.pedido",
    "lab-api:62     | | | | Redo data.lab.api.pedido",
    "lab-api:62     | | | | | Redo data.lab.api.pedido",
    "lab-api:22     | | | | | Redo data.lab.api.pedido",
    "lab-api:22     | | | | | | Redo __local83__ = data.lab.dados.pedidos[__local111__]",
    "lab-api:22     | | | | | | Redo __local111__ = data.lab.api.pedido_id",
    "lab-api:62     | | | | Fail not data.lab.api.pedido",
    "lab-api:61     | | | | Redo data.lab.api.pedido_id",
    "lab-api:17     | | | | Redo data.lab.api.pedido_id",
    "lab-api:17     | | | | | Redo __local82__ = input.caminho[1]",
    "lab-api:19     | | | | | Redo input.caminho[0] = \"pedidos\"",
    "lab-api:18     | | | | | Redo __local40__ = 2",
    "lab-api:18     | | | | | Redo count(__local110__, __local40__)",
    "lab-api:18     | | | | | Redo __local110__ = input.caminho",
    "lab-api:66     | | | Enter data.lab.api.motivos",
    "lab-api:67     | | | | Eval data.lab.api.pedido",
    "lab-api:67     | | | | Index data.lab.api.pedido (matched 1 rule)",
    "lab-api:68     | | | | Eval not data.lab.api.alcanca_pedido",
    "lab-api:68     | | | | Enter data.lab.api.alcanca_pedido",
    "lab-api:68     | | | | | Eval data.lab.api.alcanca_pedido",
    "lab-api:68     | | | | | Index data.lab.api.alcanca_pedido (matched 3 rules, early exit)",
    "lab-api:42     | | | | | Enter data.lab.api.alcanca_pedido",
    "lab-api:42     | | | | | | Eval __local118__ = data.lab.api.papeis",
    "lab-api:42     | | | | | | Index data.lab.api.papeis (matched 1 rule)",
    "lab-api:42     | | | | | | Eval internal.member_2(\"gerente\", __local118__)",
    "lab-api:42     | | | | | | Fail internal.member_2(\"gerente\", __local118__)",
    "lab-api:42     | | | | | | Redo __local118__ = data.lab.api.papeis",
    "lab-api:44     | | | | | Enter data.lab.api.alcanca_pedido",
    "lab-api:45     | | | | | | Eval __local119__ = data.lab.api.papeis",
    "lab-api:45     | | | | | | Index data.lab.api.papeis (matched 1 rule)",
    "lab-api:45     | | | | | | Eval internal.member_2(\"vendedor\", __local119__)",
    "lab-api:45     | | | | | | Fail internal.member_2(\"vendedor\", __local119__)",
    "lab-api:45     | | | | | | Redo __local119__ = data.lab.api.papeis",
    "lab-api:49     | | | | | Enter data.lab.api.alcanca_pedido",
    "lab-api:50     | | | | | | Eval __local120__ = data.lab.api.papeis",
    "lab-api:50     | | | | | | Index data.lab.api.papeis (matched 1 rule)",
    "lab-api:50     | | | | | | Eval internal.member_2(\"cliente\", __local120__)",
    "lab-api:51     | | | | | | Eval data.lab.api.pedido.dono = data.lab.api.usuario",
    "lab-api:51     | | | | | | Index data.lab.api.pedido (matched 1 rule)",
    "lab-api:51     | | | | | | Index data.lab.api.usuario (matched 1 rule)",
    "lab-api:10     | | | | | | Enter data.lab.api.usuario",
    "lab-api:10     | | | | | | | Eval __local81__ = input.usuario.nome",
    "lab-api:10     | | | | | | | Exit data.lab.api.usuario",
    "lab-api:10     | | | | | | Redo data.lab.api.usuario",
    "lab-api:10     | | | | | | | Redo __local81__ = input.usuario.nome",
    "lab-api:51     | | | | | | Fail data.lab.api.pedido.dono = data.lab.api.usuario",
    "lab-api:50     | | | | | | Redo internal.member_2(\"cliente\", __local120__)",
    "lab-api:50     | | | | | | Redo __local120__ = data.lab.api.papeis",
    "lab-api:68     | | | | | Fail data.lab.api.alcanca_pedido",
    "lab-api:69     | | | | Eval __local125__ = data.lab.api.papeis",
    "lab-api:69     | | | | Index data.lab.api.papeis (matched 1 rule)",
    "lab-api:69     | | | | Eval internal.member_2(\"cliente\", __local125__)",
    "lab-api:70     | | | | Eval __local126__ = data.lab.api.pedido_id",
    "lab-api:70     | | | | Index data.lab.api.pedido_id (matched 1 rule)",
    "lab-api:70     | | | | Eval __local127__ = data.lab.api.pedido.dono",
    "lab-api:70     | | | | Index data.lab.api.pedido (matched 1 rule)",
    "lab-api:70     | | | | Eval __local128__ = data.lab.api.usuario",
    "lab-api:70     | | | | Index data.lab.api.usuario (matched 1 rule)",
    "lab-api:70     | | | | Eval sprintf(\"dono: o pedido %s é de %s, não de %s\", [__local126__, __local127__, __local128__], __local44__)",
    "lab-api:70     | | | | Eval msg = __local44__",
    "lab-api:66     | | | | Exit data.lab.api.motivos",
    "lab-api:66     | | | Redo data.lab.api.motivos",
    "lab-api:70     | | | | Redo msg = __local44__",
    "lab-api:70     | | | | Redo sprintf(\"dono: o pedido %s é de %s, não de %s\", [__local126__, __local127__, __local128__], __local44__)",
    "lab-api:70     | | | | Redo __local128__ = data.lab.api.usuario",
    "lab-api:70     | | | | Redo __local127__ = data.lab.api.pedido.dono",
    "lab-api:70     | | | | Redo __local126__ = data.lab.api.pedido_id",
    "lab-api:69     | | | | Redo internal.member_2(\"cliente\", __local125__)",
    "lab-api:69     | | | | Redo __local125__ = data.lab.api.papeis",
    "lab-api:67     | | | | Redo data.lab.api.pedido",
    "lab-api:73     | | | Enter data.lab.api.motivos",
    "lab-api:74     | | | | Eval data.lab.api.pedido",
    "lab-api:74     | | | | Index data.lab.api.pedido (matched 1 rule)",
    "lab-api:75     | | | | Eval not data.lab.api.alcanca_pedido",
    "lab-api:75     | | | | Enter data.lab.api.alcanca_pedido",
    "lab-api:75     | | | | | Eval data.lab.api.alcanca_pedido",
    "lab-api:75     | | | | | Index data.lab.api.alcanca_pedido (matched 3 rules, early exit)",
    "lab-api:75     | | | | | Fail data.lab.api.alcanca_pedido",
    "lab-api:76     | | | | Eval __local129__ = data.lab.api.papeis",
    "lab-api:76     | | | | Index data.lab.api.papeis (matched 1 rule)",
    "lab-api:76     | | | | Eval internal.member_2(\"vendedor\", __local129__)",
    "lab-api:76     | | | | Fail internal.member_2(\"vendedor\", __local129__)",
    "lab-api:76     | | | | Redo __local129__ = data.lab.api.papeis",
    "lab-api:74     | | | | Redo data.lab.api.pedido",
    "lab-api:90     | | | Eval count(__local138__, __local47__)",
    "lab-api:90     | | | Eval __local47__ = 0",
    "lab-api:90     | | | Fail __local47__ = 0",
    "lab-api:90     | | | Redo count(__local138__, __local47__)",
    "lab-api:90     | | | Redo __local138__ = data.lab.api.motivos",
    "lab-api:89     | | | Redo data.lab.api.papel_permite",
    "lab-api:36     | | | Redo data.lab.api.papel_permite",
    "lab-api:38     | | | | Redo internal.member_2(__local116__, __local117__)",
    "lab-api:38     | | | | Redo __local117__ = data.lab.api.permissoes[papel]",
    "lab-api:30     | | | | | Redo true",
    "lab-api:38     | | | | Redo __local116__ = input.metodo",
    "lab-api:37     | | | | Redo papel = data.lab.api.papeis[__local3__]",
    "lab-api:7      | | Enter data.lab.api.allow",
    "lab-api:7      | | | Eval true",
    "lab-api:7      | | | Exit data.lab.api.allow early",
    "lab-api:93     | | Eval __local140__ = data.lab.api.motivos",
    "lab-api:93     | | Index data.lab.api.motivos (matched 4 rules)",
    "lab-api:93     | | Eval __local84__ = {\"allow\": __local139__, \"motivos\": __local140__}",
    "lab-api:93     | | Exit data.lab.api.decisao",
    "query:1        | Exit data.lab.api.decisao = _",
    "query:1        Redo data.lab.api.decisao = _",
    "query:1        | Redo data.lab.api.decisao = _",
    "lab-api:93     | Redo data.lab.api.decisao",
    "lab-api:93     | | Redo __local84__ = {\"allow\": __local139__, \"motivos\": __local140__}",
    "lab-api:93     | | Redo __local140__ = data.lab.api.motivos",
    "lab-api:93     | | Redo __local139__ = data.lab.api.allow",
    "lab-api:7      | | Redo data.lab.api.allow",
    "lab-api:7      | | | Redo true"
  ],
  "proveniencia": null,
  "metricas": {
    "counter_server_query_cache_hit": 1,
    "timer_rego_external_resolve_ns": 291,
    "timer_rego_input_parse_ns": 49292,
    "timer_rego_query_eval_ns": 467875,
    "timer_server_handler_ns": 546667
  }
};

const getEmissorChaves: ChavesEmissor = {
  "issuer": "http://backend:28380/v1/emissor",
  "jwksUrlInterna": "http://backend:28380/v1/emissor/jwks.json?instancia=78417147",
  "kidAtual": "lab-20261212-7841-1",
  "chaves": [
    {
      "kid": "lab-20261212-7841-1",
      "criadaEm": "2026-12-13T02:37:28.809080674Z",
      "atual": true
    }
  ]
};

const postEmissorTokens: TokenEmitido = {
  "token": "eyJraWQiOiJsYWItMjAyNjEyMTItNzg0MS0xIiwiYWxnIjoiUlMyNTYiLCJ0eXAiOiJKV1QifQ.eyJpc3MiOiJodHRwOi8vYmFja2VuZDoyODM4MC92MS9lbWlzc29yIiwic3ViIjoiZTM5MjhhM2ItYzRiZS0zNjUxLWFhYTMtM2E3OWJiZGZkYjA4IiwiYXVkIjoibGFiLWFwaSIsImV4cCI6MTc5NzEyOTc4OSwiaWF0IjoxNzk3MTI5NDg5LCJqdGkiOiJTdE9KOFJXMU51QWtfTmpPWU1qT3Z3IiwidHlwIjoiQmVhcmVyIiwiYXpwIjoibGFiLXNwYSIsInByZWZlcnJlZF91c2VybmFtZSI6ImJydW5vIiwicmVhbG1fYWNjZXNzIjp7InJvbGVzIjpbInZlbmRlZG9yIl19fQ.VsBi53CTkh5lIurydmPysFMzTPr6xemdPqHzclclXzyVMq5UJgkC6EYa20nRytmAmI7Esa1gZgyI5mm69R9vNaVkXEPJVtlRBv0Nh75YVdM959k5ngBanZ_VViNZTgZyqbJr2lJeLiMcbRZML4F-pYD8naBGq_TqGaLUgSeUL7fphYcve80yZaDhpJg8me9nvwi7d5WVpnQxce1v2_sYqCsT-CJXX6_VNftrOqyeVInH9GSvvr5mPcgHFCphzpie6DpceBA0F1uG07U43d8CX45B2MulVdlPWoWUiGc0YYmM3WwF2KzdUVnaf7kM6ajvW3UNQMDwC0IAIEra74XdxA",
  "kid": "lab-20261212-7841-1",
  "expiraEm": "2026-12-13T02:43:09.982241846Z",
  "cabecalho": {
    "kid": "lab-20261212-7841-1",
    "alg": "RS256",
    "typ": "JWT"
  },
  "payload": {
    "iss": "http://backend:28380/v1/emissor",
    "sub": "e3928a3b-c4be-3651-aaa3-3a79bbdfdb08",
    "aud": "lab-api",
    "exp": 1797129789,
    "iat": 1797129489,
    "jti": "StOJ8RW1NuAk_NjOYMjOvw",
    "typ": "Bearer",
    "azp": "lab-spa",
    "preferred_username": "bruno",
    "realm_access": {
      "roles": [
        "vendedor"
      ]
    }
  }
};

const postJwtAvaliar: DecisaoJwt = {
  "allow": true,
  "motivos": [],
  "valido": true,
  "usuario": "bruno",
  "papeis": [
    "vendedor"
  ],
  "kid": "lab-20261212-7841-1",
  "jwksUrl": "http://backend:28380/v1/emissor/jwks.json?instancia=78417147"
};

const getDados: DadosLab = {
  "base": {
    "departamentos": {
      "ana": "gerencia",
      "bruno": "vendas"
    },
    "horario": {
      "fim": 18,
      "inicio": 8
    },
    "log": {
      "mascarar": false
    },
    "pedidos": {
      "101": {
        "departamento": "vendas",
        "dono": "carla",
        "status": "pago",
        "valor": 250.0
      },
      "102": {
        "departamento": "suporte",
        "dono": "carla",
        "status": "enviado",
        "valor": 89.9
      },
      "103": {
        "departamento": "vendas",
        "dono": "diego",
        "status": "pago",
        "valor": 1200.0
      },
      "104": {
        "departamento": "financeiro",
        "dono": "elisa",
        "status": "aberto",
        "valor": 430.0
      },
      "105": {
        "departamento": "suporte",
        "dono": "bruno",
        "status": "pago",
        "valor": 75.5
      },
      "106": {
        "departamento": "financeiro",
        "dono": "diego",
        "status": "cancelado",
        "valor": 980.0
      },
      "107": {
        "departamento": "vendas",
        "dono": "carla",
        "status": "aberto",
        "valor": 42.0
      },
      "108": {
        "departamento": "vendas",
        "dono": "elisa",
        "status": "enviado",
        "valor": 310.0
      }
    }
  },
  "bundle": {
    "departamentos": {
      "ana": "gerencia",
      "bruno": "vendas"
    },
    "estoque": {
      "bone": 5,
      "camiseta": 30,
      "caneca": 0
    },
    "loja": {
      "desconto": 0,
      "frete_gratis": false,
      "itens_sem_estoque": [],
      "parametros": {
        "cupons": [
          "BEMVINDO"
        ],
        "desconto_cupom": 5,
        "desconto_vip": 10,
        "frete_gratis_acima": 200,
        "limite_pedido": 5000
      },
      "pode_finalizar": false,
      "resumo": {
        "desconto": 0,
        "frete_gratis": false,
        "itens_sem_estoque": [],
        "pode_finalizar": false
      }
    },
    "loja_test": {
      "camiseta": {
        "quantidade": 2,
        "sku": "camiseta"
      },
      "caneca": {
        "quantidade": 1,
        "sku": "caneca"
      },
      "test_cliente_vip_tem_frete_gratis": true,
      "test_desconto_vip": true,
      "test_estoque_vem_dos_dados_do_bundle": true,
      "test_frete_gratis_acima_do_minimo": true,
      "test_item_sem_estoque": true,
      "test_nao_finaliza_sem_estoque": true,
      "test_pode_finalizar_com_estoque": true,
      "test_sem_desconto": true,
      "test_sem_frete_gratis_abaixo_do_minimo": true
    },
    "parametros": {
      "cupons": [
        "BEMVINDO"
      ],
      "desconto_cupom": 5,
      "desconto_vip": 10,
      "frete_gratis_acima": 200,
      "limite_pedido": 5000
    }
  },
  "virtual": {
    "allow": false,
    "decisao": {
      "allow": false,
      "motivos": []
    },
    "motivos": [],
    "papeis": [],
    "permissoes": {
      "cliente": [
        "GET",
        "POST"
      ],
      "gerente": [
        "DELETE",
        "GET",
        "POST"
      ],
      "vendedor": [
        "DELETE",
        "GET",
        "POST"
      ]
    }
  },
  "revisaoBundle": "r1-223728"
};

const postDadosComparar: ComparacaoFontes = {
  "usuario": "bruno",
  "fontes": [
    {
      "fonte": "PUSH",
      "regra": "fonte_push",
      "valor": "vendas",
      "avaliacaoMs": 0.01,
      "descricao": "data.lab.dados, gravado pela API REST: muda na hora"
    },
    {
      "fonte": "BUNDLE",
      "regra": "fonte_bundle",
      "valor": "vendas",
      "avaliacaoMs": 0.01,
      "descricao": "data.lab.bundle, dentro do bundle: muda só na próxima revisão ativada"
    },
    {
      "fonte": "HTTP_SEND",
      "regra": "fonte_http",
      "valor": "vendas",
      "avaliacaoMs": 85.79,
      "descricao": "http.send ao serviço de RH a cada decisão: sempre fresco, paga a latência"
    },
    {
      "fonte": "HTTP_SEND_CACHE",
      "regra": "fonte_http_cache",
      "valor": "vendas",
      "avaliacaoMs": 0.06,
      "descricao": "http.send com force_cache (30 s): rápido, pode ficar desatualizado"
    }
  ]
};

const getBundle: EstadoBundle = {
  "arquivos": [
    {
      "caminho": "lab/bundle/loja.rego",
      "conteudo": "# Regras da loja distribuídas por BUNDLE (raiz lab/bundle): o OPA baixa, verifica a assinatura e ativa.\n# Edite no módulo 7 (Bundles) e teste no módulo 6 (Testes de política).\npackage lab.bundle.loja\n\nparametros := data.lab.bundle.parametros\n\ndefault frete_gratis := false\n\nfrete_gratis if input.pedido.valor >= parametros.frete_gratis_acima\n\nfrete_gratis if input.cliente.vip\n\n# else: a primeira condição que valer decide (sem conflito entre valores)\ndesconto := parametros.desconto_vip if {\n\tinput.cliente.vip\n} else := parametros.desconto_cupom if {\n\tinput.pedido.cupom in parametros.cupons\n} else := 0\n\nitens_sem_estoque contains item.sku if {\n\tsome item in input.pedido.itens\n\tobject.get(data.lab.bundle.estoque, item.sku, 0) < item.quantidade\n}\n\ndefault pode_finalizar := false\n\npode_finalizar if {\n\tcount(input.pedido.itens) > 0\n\tcount(itens_sem_estoque) == 0\n\tinput.pedido.valor <= parametros.limite_pedido\n}\n\nresumo := {\n\t\"frete_gratis\": frete_gratis,\n\t\"desconto\": desconto,\n\t\"itens_sem_estoque\": itens_sem_estoque,\n\t\"pode_finalizar\": pode_finalizar,\n}\n",
      "modificado": false
    },
    {
      "caminho": "lab/bundle/loja_test.rego",
      "conteudo": "# Testes das regras da loja: opa test roda toda regra que começa com test_.\n# \"with\" troca o input (ou um dado) só durante aquela expressão.\npackage lab.bundle.loja_test\n\nimport data.lab.bundle.loja\n\ncamiseta := {\"sku\": \"camiseta\", \"quantidade\": 2}\n\ncaneca := {\"sku\": \"caneca\", \"quantidade\": 1}\n\ntest_frete_gratis_acima_do_minimo if {\n\tloja.frete_gratis with input as {\"pedido\": {\"valor\": 250, \"itens\": [camiseta]}}\n}\n\ntest_sem_frete_gratis_abaixo_do_minimo if {\n\tnot loja.frete_gratis with input as {\"pedido\": {\"valor\": 50, \"itens\": [camiseta]}}\n}\n\ntest_cliente_vip_tem_frete_gratis if {\n\tloja.frete_gratis with input as {\"pedido\": {\"valor\": 10, \"itens\": [camiseta]}, \"cliente\": {\"vip\": true}}\n}\n\ntest_desconto_vip if {\n\tloja.desconto == 10 with input as {\"pedido\": {\"valor\": 10, \"itens\": []}, \"cliente\": {\"vip\": true}}\n}\n\ntest_sem_desconto if {\n\tloja.desconto == 0 with input as {\"pedido\": {\"valor\": 10, \"itens\": []}}\n}\n\ntest_item_sem_estoque if {\n\tloja.itens_sem_estoque == {\"caneca\"} with input as {\"pedido\": {\"valor\": 10, \"itens\": [camiseta, caneca]}}\n}\n\ntest_pode_finalizar_com_estoque if {\n\tloja.pode_finalizar with input as {\"pedido\": {\"valor\": 80, \"itens\": [camiseta]}}\n}\n\ntest_nao_finaliza_sem_estoque if {\n\tnot loja.pode_finalizar with input as {\"pedido\": {\"valor\": 80, \"itens\": [caneca]}}\n}\n\ntest_estoque_vem_dos_dados_do_bundle if {\n\tloja.pode_finalizar with input as {\"pedido\": {\"valor\": 80, \"itens\": [caneca]}}\n\t\twith data.lab.bundle.estoque as {\"caneca\": 3}\n}\n",
      "modificado": false
    },
    {
      "caminho": "lab/bundle/data.json",
      "conteudo": "{\n  \"parametros\": {\n    \"frete_gratis_acima\": 200,\n    \"desconto_vip\": 10,\n    \"desconto_cupom\": 5,\n    \"cupons\": [\"BEMVINDO\"],\n    \"limite_pedido\": 5000\n  },\n  \"estoque\": { \"camiseta\": 30, \"caneca\": 0, \"bone\": 5 },\n  \"departamentos\": { \"ana\": \"gerencia\", \"bruno\": \"vendas\" }\n}\n",
      "modificado": false
    },
    {
      "caminho": "system/log/mask.rego",
      "conteudo": "# Mascaramento dos decision logs: o OPA apaga estes campos ANTES de enviar o log ao backend.\n# O evento chega com \"erased\": [\"/input/senha\", ...] dizendo o que foi removido.\n# Liga e desliga por data.lab.dados.log.mascarar (gravado pela API, fora das raízes do bundle).\npackage system.log\n\nmask contains \"/input/senha\" if data.lab.dados.log.mascarar\n\nmask contains \"/input/cartao\" if data.lab.dados.log.mascarar\n\n# drop descarta o evento inteiro: as leituras internas do backend (o badge de saúde lê data.lab.config\n# a cada poucos segundos; a tela de decisões lê o estado da máscara) não viram decision log.\ndrop if input.path in {\"lab/config\", \"lab/dados/log/mascarar\"}\n",
      "modificado": false
    },
    {
      "caminho": "system/log/mask_test.rego",
      "conteudo": "package system.log.mask_test\n\nimport data.system.log\n\ntest_mascara_desligada if {\n\tcount(log.mask) == 0 with data.lab.dados.log.mascarar as false\n}\n\ntest_mascara_ligada if {\n\tlog.mask == {\"/input/senha\", \"/input/cartao\"} with data.lab.dados.log.mascarar as true\n}\n\ntest_descarta_leitura_interna if {\n\tlog.drop with input as {\"path\": \"lab/config\"}\n}\n\ntest_mantem_decisao_da_loja if {\n\tnot log.drop with input as {\"path\": \"lab/api/decisao\"}\n}\n",
      "modificado": false
    }
  ],
  "manifesto": {
    "revision": "r1-223728",
    "roots": [
      "lab/bundle",
      "system/log"
    ]
  },
  "revisaoPublicada": "r1-223728",
  "revisaoAtiva": "r1-223728",
  "publicacoes": [
    {
      "revisao": "r1-223728",
      "modo": "NORMAL",
      "quando": "2026-12-13T02:37:28.588288632Z",
      "tamanhoBytes": 2842,
      "assinado": true,
      "arquivos": [
        "data.json",
        "lab/bundle/loja.rego",
        "lab/bundle/loja_test.rego",
        "system/log/mask.rego",
        "system/log/mask_test.rego",
        ".signatures.json",
        ".manifest"
      ],
      "mensagem": "Publicado: o OPA busca a revisão nova em até 20 s (polling de 10 a 20 s)."
    }
  ],
  "status": {
    "revisaoAtiva": "r1-223728",
    "ultimaRequisicao": "2026-12-13T02:38:07.30093397Z",
    "ultimoDownload": "2026-12-13T02:37:30.54405555Z",
    "ultimaAtivacao": "2026-12-13T02:37:30.547192175Z",
    "erros": [],
    "versaoOpa": "1.23.2"
  },
  "consultasDoOpa": 3
};

const postBundleAvaliar: AvaliacaoBundle = {
  "resultado": {
    "desconto": 5,
    "frete_gratis": true,
    "itens_sem_estoque": [],
    "pode_finalizar": true
  },
  "revisao": "r1-223728"
};

const postTestesExecutar: ResultadoTestes = {
  "passou": true,
  "total": 13,
  "falhas": 0,
  "testes": [
    {
      "pacote": "data.lab.bundle.loja_test",
      "nome": "test_sem_desconto",
      "ok": true,
      "duracaoMs": 0.17,
      "falha": null
    },
    {
      "pacote": "data.lab.bundle.loja_test",
      "nome": "test_desconto_vip",
      "ok": true,
      "duracaoMs": 0.23,
      "falha": null
    },
    {
      "pacote": "data.system.log.mask_test",
      "nome": "test_mantem_decisao_da_loja",
      "ok": true,
      "duracaoMs": 0.59,
      "falha": null
    },
    {
      "pacote": "data.lab.bundle.loja_test",
      "nome": "test_item_sem_estoque",
      "ok": true,
      "duracaoMs": 0.24,
      "falha": null
    },
    {
      "pacote": "data.system.log.mask_test",
      "nome": "test_mascara_desligada",
      "ok": true,
      "duracaoMs": 0.69,
      "falha": null
    },
    {
      "pacote": "data.lab.bundle.loja_test",
      "nome": "test_pode_finalizar_com_estoque",
      "ok": true,
      "duracaoMs": 0.73,
      "falha": null
    },
    {
      "pacote": "data.system.log.mask_test",
      "nome": "test_descarta_leitura_interna",
      "ok": true,
      "duracaoMs": 0.46,
      "falha": null
    },
    {
      "pacote": "data.system.log.mask_test",
      "nome": "test_mascara_ligada",
      "ok": true,
      "duracaoMs": 0.91,
      "falha": null
    },
    {
      "pacote": "data.lab.bundle.loja_test",
      "nome": "test_frete_gratis_acima_do_minimo",
      "ok": true,
      "duracaoMs": 0.29,
      "falha": null
    },
    {
      "pacote": "data.lab.bundle.loja_test",
      "nome": "test_cliente_vip_tem_frete_gratis",
      "ok": true,
      "duracaoMs": 0.95,
      "falha": null
    },
    {
      "pacote": "data.lab.bundle.loja_test",
      "nome": "test_sem_frete_gratis_abaixo_do_minimo",
      "ok": true,
      "duracaoMs": 0.36,
      "falha": null
    },
    {
      "pacote": "data.lab.bundle.loja_test",
      "nome": "test_estoque_vem_dos_dados_do_bundle",
      "ok": true,
      "duracaoMs": 0.5,
      "falha": null
    },
    {
      "pacote": "data.lab.bundle.loja_test",
      "nome": "test_nao_finaliza_sem_estoque",
      "ok": true,
      "duracaoMs": 0.64,
      "falha": null
    }
  ],
  "cobertura": {
    "percentual": 85.5,
    "arquivos": [
      {
        "arquivo": "lab/bundle/loja.rego",
        "percentual": 65.2,
        "naoCobertas": [
          16,
          17,
          33,
          34,
          35,
          36,
          37,
          38
        ]
      },
      {
        "arquivo": "system/log/mask.rego",
        "percentual": 100.0,
        "naoCobertas": []
      }
    ]
  }
};

const postTestesCheck: SaidaProcesso = {
  "ok": true,
  "codigoSaida": 0,
  "saida": null
};

const postTestesFmt: Formatacao = {
  "ok": true,
  "arquivos": [],
  "erro": null
};

const getDecisoes: Decisoes = {
  "mascaramentoAtivo": false,
  "total": 40,
  "decisoes": [
    {
      "decisionId": "1f7e1521-1fad-4b52-9e2b-f89daec8f045",
      "quando": "2026-12-13T02:37:57.860210715Z",
      "caminho": "lab/api/decisao",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "caminho": [
          "pedidos",
          "101"
        ],
        "cartao": "4111111111111111",
        "hora": 20,
        "metodo": "DELETE",
        "usuario": {
          "nome": "bruno",
          "papeis": [
            "vendedor"
          ]
        }
      },
      "resultado": {
        "allow": false,
        "motivos": [
          "horário: cancelar só no horário comercial (8h às 18h); são 20h"
        ]
      },
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 0,
        "timer_rego_external_resolve_ns": 750,
        "timer_rego_input_parse_ns": 124667,
        "timer_rego_query_compile_ns": 103625,
        "timer_rego_query_eval_ns": 496375,
        "timer_server_handler_ns": 903458
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "8e0d38fb-d016-43d2-83ad-b564d02d2d36",
      "quando": "2026-12-13T02:37:57.692595798Z",
      "caminho": "lab/filtros/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "pedido": {
          "departamento": "vendas",
          "dono": "elisa",
          "id": "108",
          "status": "enviado",
          "valor": 310.0
        },
        "usuario": {
          "nome": "ana",
          "papeis": [
            "gerente"
          ]
        }
      },
      "resultado": true,
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_input_parse_ns": 49708,
        "timer_rego_query_eval_ns": 12584,
        "timer_server_handler_ns": 73792
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "a28681a4-ed11-48c1-9664-2ae13be7f0b0",
      "quando": "2026-12-13T02:37:57.691753923Z",
      "caminho": "lab/filtros/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "pedido": {
          "departamento": "vendas",
          "dono": "carla",
          "id": "107",
          "status": "aberto",
          "valor": 42.0
        },
        "usuario": {
          "nome": "ana",
          "papeis": [
            "gerente"
          ]
        }
      },
      "resultado": true,
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_input_parse_ns": 21375,
        "timer_rego_query_eval_ns": 8125,
        "timer_server_handler_ns": 36667
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "c2b0a2be-caf9-4acf-a313-a89e3f23507a",
      "quando": "2026-12-13T02:37:57.690919048Z",
      "caminho": "lab/filtros/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "pedido": {
          "departamento": "financeiro",
          "dono": "diego",
          "id": "106",
          "status": "cancelado",
          "valor": 980.0
        },
        "usuario": {
          "nome": "ana",
          "papeis": [
            "gerente"
          ]
        }
      },
      "resultado": true,
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_input_parse_ns": 26250,
        "timer_rego_query_eval_ns": 9875,
        "timer_server_handler_ns": 44791
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "6ab49ec0-5be2-4b8f-83bc-0cbe8ebe3c62",
      "quando": "2026-12-13T02:37:57.689922007Z",
      "caminho": "lab/filtros/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "pedido": {
          "departamento": "suporte",
          "dono": "bruno",
          "id": "105",
          "status": "pago",
          "valor": 75.5
        },
        "usuario": {
          "nome": "ana",
          "papeis": [
            "gerente"
          ]
        }
      },
      "resultado": true,
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_input_parse_ns": 56958,
        "timer_rego_query_eval_ns": 17333,
        "timer_server_handler_ns": 87875
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "064eb211-8000-42a0-9cb9-81387bdd0a72",
      "quando": "2026-12-13T02:37:57.68886009Z",
      "caminho": "lab/filtros/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "pedido": {
          "departamento": "financeiro",
          "dono": "elisa",
          "id": "104",
          "status": "aberto",
          "valor": 430.0
        },
        "usuario": {
          "nome": "ana",
          "papeis": [
            "gerente"
          ]
        }
      },
      "resultado": true,
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_input_parse_ns": 44250,
        "timer_rego_query_eval_ns": 10083,
        "timer_server_handler_ns": 62000
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "d05e4020-44fc-4e9b-9b6a-f3269c97c8b9",
      "quando": "2026-12-13T02:37:57.687850257Z",
      "caminho": "lab/filtros/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "pedido": {
          "departamento": "vendas",
          "dono": "diego",
          "id": "103",
          "status": "pago",
          "valor": 1200.0
        },
        "usuario": {
          "nome": "ana",
          "papeis": [
            "gerente"
          ]
        }
      },
      "resultado": true,
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_input_parse_ns": 39083,
        "timer_rego_query_eval_ns": 9000,
        "timer_server_handler_ns": 55583
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "4bdde7cd-6e5c-442d-afa4-664ed59dd30e",
      "quando": "2026-12-13T02:37:57.686829673Z",
      "caminho": "lab/filtros/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "pedido": {
          "departamento": "suporte",
          "dono": "carla",
          "id": "102",
          "status": "enviado",
          "valor": 89.9
        },
        "usuario": {
          "nome": "ana",
          "papeis": [
            "gerente"
          ]
        }
      },
      "resultado": true,
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_input_parse_ns": 54209,
        "timer_rego_query_eval_ns": 15000,
        "timer_server_handler_ns": 80375
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "6f4fa3e1-319a-48f7-b932-b7573321a7ae",
      "quando": "2026-12-13T02:37:57.685666257Z",
      "caminho": "lab/filtros/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "pedido": {
          "departamento": "vendas",
          "dono": "carla",
          "id": "101",
          "status": "pago",
          "valor": 250.0
        },
        "usuario": {
          "nome": "ana",
          "papeis": [
            "gerente"
          ]
        }
      },
      "resultado": true,
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 0,
        "timer_rego_input_parse_ns": 60250,
        "timer_rego_query_compile_ns": 44334,
        "timer_rego_query_eval_ns": 19250,
        "timer_server_handler_ns": 188209
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "1352f3f7-12b4-4502-b2f8-d1b8d7c3fdf8",
      "quando": "2026-12-13T02:37:57.683627132Z",
      "caminho": "lab/dados/pedidos",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": null,
      "resultado": {
        "101": {
          "departamento": "vendas",
          "dono": "carla",
          "status": "pago",
          "valor": 250.0
        },
        "102": {
          "departamento": "suporte",
          "dono": "carla",
          "status": "enviado",
          "valor": 89.9
        },
        "103": {
          "departamento": "vendas",
          "dono": "diego",
          "status": "pago",
          "valor": 1200.0
        },
        "104": {
          "departamento": "financeiro",
          "dono": "elisa",
          "status": "aberto",
          "valor": 430.0
        },
        "105": {
          "departamento": "suporte",
          "dono": "bruno",
          "status": "pago",
          "valor": 75.5
        },
        "106": {
          "departamento": "financeiro",
          "dono": "diego",
          "status": "cancelado",
          "valor": 980.0
        },
        "107": {
          "departamento": "vendas",
          "dono": "carla",
          "status": "aberto",
          "valor": 42.0
        },
        "108": {
          "departamento": "vendas",
          "dono": "elisa",
          "status": "enviado",
          "valor": 310.0
        }
      },
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 0,
        "timer_rego_external_resolve_ns": 208,
        "timer_rego_input_parse_ns": 1667,
        "timer_rego_query_compile_ns": 53291,
        "timer_rego_query_eval_ns": 8333,
        "timer_server_handler_ns": 172166
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "4d4ecb53-62e9-41bc-ae74-4132ec520539",
      "quando": "2026-12-13T02:37:57.68210834Z",
      "caminho": "lab/dados",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": null,
      "resultado": {
        "departamentos": {
          "ana": "gerencia",
          "bruno": "vendas"
        },
        "horario": {
          "fim": 18,
          "inicio": 8
        },
        "log": {
          "mascarar": false
        },
        "pedidos": {
          "101": {
            "departamento": "vendas",
            "dono": "carla",
            "status": "pago",
            "valor": 250.0
          },
          "102": {
            "departamento": "suporte",
            "dono": "carla",
            "status": "enviado",
            "valor": 89.9
          },
          "103": {
            "departamento": "vendas",
            "dono": "diego",
            "status": "pago",
            "valor": 1200.0
          },
          "104": {
            "departamento": "financeiro",
            "dono": "elisa",
            "status": "aberto",
            "valor": 430.0
          },
          "105": {
            "departamento": "suporte",
            "dono": "bruno",
            "status": "pago",
            "valor": 75.5
          },
          "106": {
            "departamento": "financeiro",
            "dono": "diego",
            "status": "cancelado",
            "valor": 980.0
          },
          "107": {
            "departamento": "vendas",
            "dono": "carla",
            "status": "aberto",
            "valor": 42.0
          },
          "108": {
            "departamento": "vendas",
            "dono": "elisa",
            "status": "enviado",
            "valor": 310.0
          }
        }
      },
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 0,
        "timer_rego_external_resolve_ns": 292,
        "timer_rego_input_parse_ns": 1166,
        "timer_rego_query_compile_ns": 43708,
        "timer_rego_query_eval_ns": 9875,
        "timer_server_handler_ns": 139750
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "",
      "quando": "2026-12-13T02:37:57.680613257Z",
      "caminho": "lab/filtros/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "usuario": {
          "nome": "ana",
          "papeis": [
            "gerente"
          ]
        }
      },
      "resultado": {
        "query": ""
      },
      "removidos": [],
      "metricas": {
        "timer_compile_eval_constraints_ns": 32833,
        "timer_compile_extract_annotations_mask_ns": 3791,
        "timer_compile_prep_partial_ns": 35708,
        "timer_compile_translate_queries_ns": 2334,
        "timer_rego_partial_eval_ns": 56458,
        "timer_rego_query_compile_ns": 16458,
        "timer_rego_query_parse_ns": 96208,
        "timer_server_handler_ns": 5274875
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "6bfd1c3d-c44c-4698-ba0b-8d8ae2f35221",
      "quando": "2026-12-13T02:37:43.869792625Z",
      "caminho": "lab/dados",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": null,
      "resultado": {
        "departamentos": {
          "ana": "gerencia",
          "bruno": "vendas"
        },
        "horario": {
          "fim": 18,
          "inicio": 8
        },
        "log": {
          "mascarar": false
        },
        "pedidos": {
          "101": {
            "departamento": "vendas",
            "dono": "carla",
            "status": "pago",
            "valor": 250.0
          },
          "102": {
            "departamento": "suporte",
            "dono": "carla",
            "status": "enviado",
            "valor": 89.9
          },
          "103": {
            "departamento": "vendas",
            "dono": "diego",
            "status": "pago",
            "valor": 1200.0
          },
          "104": {
            "departamento": "financeiro",
            "dono": "elisa",
            "status": "aberto",
            "valor": 430.0
          },
          "105": {
            "departamento": "suporte",
            "dono": "bruno",
            "status": "pago",
            "valor": 75.5
          },
          "106": {
            "departamento": "financeiro",
            "dono": "diego",
            "status": "cancelado",
            "valor": 980.0
          },
          "107": {
            "departamento": "vendas",
            "dono": "carla",
            "status": "aberto",
            "valor": 42.0
          },
          "108": {
            "departamento": "vendas",
            "dono": "elisa",
            "status": "enviado",
            "valor": 310.0
          }
        }
      },
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_external_resolve_ns": 208,
        "timer_rego_input_parse_ns": 1167,
        "timer_rego_query_eval_ns": 12750,
        "timer_server_handler_ns": 43208
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "90f736de-83b9-46b6-aeac-d48bb3e3c183",
      "quando": "2026-12-13T02:37:43.838329Z",
      "caminho": "lab/filtros/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "pedido": {
          "departamento": "vendas",
          "dono": "elisa",
          "id": "108",
          "status": "enviado",
          "valor": 310.0
        },
        "usuario": {
          "nome": "bruno",
          "papeis": [
            "vendedor"
          ]
        }
      },
      "resultado": true,
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_external_resolve_ns": 83,
        "timer_rego_input_parse_ns": 25708,
        "timer_rego_query_eval_ns": 9917,
        "timer_server_handler_ns": 41334
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "11fb72ef-984e-43a8-bc82-1655f3ed9a17",
      "quando": "2026-12-13T02:37:43.837574542Z",
      "caminho": "lab/filtros/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "pedido": {
          "departamento": "vendas",
          "dono": "carla",
          "id": "107",
          "status": "aberto",
          "valor": 42.0
        },
        "usuario": {
          "nome": "bruno",
          "papeis": [
            "vendedor"
          ]
        }
      },
      "resultado": true,
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_external_resolve_ns": 83,
        "timer_rego_input_parse_ns": 25875,
        "timer_rego_query_eval_ns": 9250,
        "timer_server_handler_ns": 40584
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "8b30b390-89f1-40aa-8d0f-cbc955514b1b",
      "quando": "2026-12-13T02:37:43.836827167Z",
      "caminho": "lab/filtros/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "pedido": {
          "departamento": "financeiro",
          "dono": "diego",
          "id": "106",
          "status": "cancelado",
          "valor": 980.0
        },
        "usuario": {
          "nome": "bruno",
          "papeis": [
            "vendedor"
          ]
        }
      },
      "resultado": null,
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_external_resolve_ns": 250,
        "timer_rego_input_parse_ns": 35208,
        "timer_rego_query_eval_ns": 8333,
        "timer_server_handler_ns": 50292
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "e53455fd-edd6-4d77-ae1b-459a357195fc",
      "quando": "2026-12-13T02:37:43.835857917Z",
      "caminho": "lab/filtros/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "pedido": {
          "departamento": "suporte",
          "dono": "bruno",
          "id": "105",
          "status": "pago",
          "valor": 75.5
        },
        "usuario": {
          "nome": "bruno",
          "papeis": [
            "vendedor"
          ]
        }
      },
      "resultado": true,
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_external_resolve_ns": 83,
        "timer_rego_input_parse_ns": 20333,
        "timer_rego_query_eval_ns": 13917,
        "timer_server_handler_ns": 41750
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "180678fd-751b-44c0-8f66-9ed9cbf8c202",
      "quando": "2026-12-13T02:37:43.835065708Z",
      "caminho": "lab/filtros/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "pedido": {
          "departamento": "financeiro",
          "dono": "elisa",
          "id": "104",
          "status": "aberto",
          "valor": 430.0
        },
        "usuario": {
          "nome": "bruno",
          "papeis": [
            "vendedor"
          ]
        }
      },
      "resultado": null,
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_external_resolve_ns": 83,
        "timer_rego_input_parse_ns": 32000,
        "timer_rego_query_eval_ns": 9958,
        "timer_server_handler_ns": 49666
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "0eb6a032-96a9-4146-8d83-1dbfaf66cd70",
      "quando": "2026-12-13T02:37:43.834212208Z",
      "caminho": "lab/filtros/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "pedido": {
          "departamento": "vendas",
          "dono": "diego",
          "id": "103",
          "status": "pago",
          "valor": 1200.0
        },
        "usuario": {
          "nome": "bruno",
          "papeis": [
            "vendedor"
          ]
        }
      },
      "resultado": true,
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_external_resolve_ns": 83,
        "timer_rego_input_parse_ns": 34708,
        "timer_rego_query_eval_ns": 12542,
        "timer_server_handler_ns": 54792
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "b4cb70fa-1b6c-4545-8275-2c039c4cf3a6",
      "quando": "2026-12-13T02:37:43.833347708Z",
      "caminho": "lab/filtros/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "pedido": {
          "departamento": "suporte",
          "dono": "carla",
          "id": "102",
          "status": "enviado",
          "valor": 89.9
        },
        "usuario": {
          "nome": "bruno",
          "papeis": [
            "vendedor"
          ]
        }
      },
      "resultado": true,
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_external_resolve_ns": 125,
        "timer_rego_input_parse_ns": 35625,
        "timer_rego_query_eval_ns": 17250,
        "timer_server_handler_ns": 60750
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "cada4e44-6e84-4971-96bf-00914b8c2748",
      "quando": "2026-12-13T02:37:43.832155958Z",
      "caminho": "lab/filtros/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "pedido": {
          "departamento": "vendas",
          "dono": "carla",
          "id": "101",
          "status": "pago",
          "valor": 250.0
        },
        "usuario": {
          "nome": "bruno",
          "papeis": [
            "vendedor"
          ]
        }
      },
      "resultado": true,
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 0,
        "timer_rego_external_resolve_ns": 83,
        "timer_rego_input_parse_ns": 43083,
        "timer_rego_query_compile_ns": 20958,
        "timer_rego_query_eval_ns": 12542,
        "timer_server_handler_ns": 111208
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "f40458da-82dd-45c3-b18a-25d7c244315c",
      "quando": "2026-12-13T02:37:43.83123225Z",
      "caminho": "lab/dados/pedidos",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": null,
      "resultado": {
        "101": {
          "departamento": "vendas",
          "dono": "carla",
          "status": "pago",
          "valor": 250.0
        },
        "102": {
          "departamento": "suporte",
          "dono": "carla",
          "status": "enviado",
          "valor": 89.9
        },
        "103": {
          "departamento": "vendas",
          "dono": "diego",
          "status": "pago",
          "valor": 1200.0
        },
        "104": {
          "departamento": "financeiro",
          "dono": "elisa",
          "status": "aberto",
          "valor": 430.0
        },
        "105": {
          "departamento": "suporte",
          "dono": "bruno",
          "status": "pago",
          "valor": 75.5
        },
        "106": {
          "departamento": "financeiro",
          "dono": "diego",
          "status": "cancelado",
          "valor": 980.0
        },
        "107": {
          "departamento": "vendas",
          "dono": "carla",
          "status": "aberto",
          "valor": 42.0
        },
        "108": {
          "departamento": "vendas",
          "dono": "elisa",
          "status": "enviado",
          "valor": 310.0
        }
      },
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 0,
        "timer_rego_external_resolve_ns": 83,
        "timer_rego_input_parse_ns": 291,
        "timer_rego_query_compile_ns": 28667,
        "timer_rego_query_eval_ns": 4208,
        "timer_server_handler_ns": 79625
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "56fcf4f0-d9e4-42aa-9c5f-2594ad74690b",
      "quando": "2026-12-13T02:37:43.830379292Z",
      "caminho": "lab/dados",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": null,
      "resultado": {
        "departamentos": {
          "ana": "gerencia",
          "bruno": "vendas"
        },
        "horario": {
          "fim": 18,
          "inicio": 8
        },
        "log": {
          "mascarar": false
        },
        "pedidos": {
          "101": {
            "departamento": "vendas",
            "dono": "carla",
            "status": "pago",
            "valor": 250.0
          },
          "102": {
            "departamento": "suporte",
            "dono": "carla",
            "status": "enviado",
            "valor": 89.9
          },
          "103": {
            "departamento": "vendas",
            "dono": "diego",
            "status": "pago",
            "valor": 1200.0
          },
          "104": {
            "departamento": "financeiro",
            "dono": "elisa",
            "status": "aberto",
            "valor": 430.0
          },
          "105": {
            "departamento": "suporte",
            "dono": "bruno",
            "status": "pago",
            "valor": 75.5
          },
          "106": {
            "departamento": "financeiro",
            "dono": "diego",
            "status": "cancelado",
            "valor": 980.0
          },
          "107": {
            "departamento": "vendas",
            "dono": "carla",
            "status": "aberto",
            "valor": 42.0
          },
          "108": {
            "departamento": "vendas",
            "dono": "elisa",
            "status": "enviado",
            "valor": 310.0
          }
        }
      },
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_external_resolve_ns": 166,
        "timer_rego_input_parse_ns": 708,
        "timer_rego_query_eval_ns": 7834,
        "timer_server_handler_ns": 26375
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "",
      "quando": "2026-12-13T02:37:43.829508333Z",
      "caminho": "lab/filtros/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "usuario": {
          "nome": "bruno",
          "papeis": [
            "vendedor"
          ]
        }
      },
      "resultado": {
        "query": "WHERE (pedidos.departamento = E'vendas' OR (pedidos.departamento = E'suporte' AND pedidos.status <> E'cancelado'))"
      },
      "removidos": [],
      "metricas": {
        "timer_compile_eval_constraints_ns": 19875,
        "timer_compile_extract_annotations_mask_ns": 1375,
        "timer_compile_prep_partial_ns": 22875,
        "timer_compile_translate_queries_ns": 41667,
        "timer_rego_external_resolve_ns": 83,
        "timer_rego_partial_eval_ns": 151292,
        "timer_rego_query_compile_ns": 13209,
        "timer_rego_query_parse_ns": 68417,
        "timer_server_handler_ns": 3699875
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "92182793-56ff-4a94-a593-12bffc61aec3",
      "quando": "2026-12-13T02:37:43.749623583Z",
      "caminho": "lab/bundle/loja/resumo",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "cliente": {
          "vip": false
        },
        "pedido": {
          "cupom": "BEMVINDO",
          "itens": [
            {
              "quantidade": 2,
              "sku": "camiseta"
            }
          ],
          "valor": 250
        }
      },
      "resultado": {
        "desconto": 5,
        "frete_gratis": true,
        "itens_sem_estoque": [],
        "pode_finalizar": true
      },
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 0,
        "timer_rego_external_resolve_ns": 333,
        "timer_rego_input_parse_ns": 56833,
        "timer_rego_query_compile_ns": 56333,
        "timer_rego_query_eval_ns": 79000,
        "timer_server_handler_ns": 274583
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "0ca5598c-51b4-4cd2-b127-15ee23d00480",
      "quando": "2026-12-13T02:37:43.729644125Z",
      "caminho": "lab/api/fonte_http_cache",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "usuario": "bruno"
      },
      "resultado": "vendas",
      "removidos": [],
      "metricas": {
        "counter_rego_builtin_http_send_network_requests": 1,
        "counter_server_query_cache_hit": 0,
        "timer_rego_builtin_http_send_ns": 83237792,
        "timer_rego_external_resolve_ns": 125,
        "timer_rego_input_parse_ns": 32041,
        "timer_rego_query_compile_ns": 38708,
        "timer_rego_query_eval_ns": 83277208,
        "timer_server_handler_ns": 83416500
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "3ef01b5b-cdaf-4dc9-871c-05d3260f1a5b",
      "quando": "2026-12-13T02:37:43.644953875Z",
      "caminho": "lab/api/fonte_http",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "usuario": "bruno"
      },
      "resultado": "vendas",
      "removidos": [],
      "metricas": {
        "counter_rego_builtin_http_send_network_requests": 1,
        "counter_server_query_cache_hit": 0,
        "timer_rego_builtin_http_send_ns": 82272042,
        "timer_rego_external_resolve_ns": 42,
        "timer_rego_input_parse_ns": 29208,
        "timer_rego_query_compile_ns": 25917,
        "timer_rego_query_eval_ns": 82308125,
        "timer_server_handler_ns": 82428666
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "ddcc5164-ebf2-4b46-b47f-0f13e53f64f4",
      "quando": "2026-12-13T02:37:43.561786667Z",
      "caminho": "lab/api/fonte_bundle",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "usuario": "bruno"
      },
      "resultado": "vendas",
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 0,
        "timer_rego_external_resolve_ns": 125,
        "timer_rego_input_parse_ns": 24791,
        "timer_rego_query_compile_ns": 35500,
        "timer_rego_query_eval_ns": 15917,
        "timer_server_handler_ns": 131417
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "8e849285-e626-49da-ac26-a15f9a7bbffb",
      "quando": "2026-12-13T02:37:43.560531Z",
      "caminho": "lab/api/fonte_push",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "usuario": "bruno"
      },
      "resultado": "vendas",
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 0,
        "timer_rego_external_resolve_ns": 250,
        "timer_rego_input_parse_ns": 27459,
        "timer_rego_query_compile_ns": 50959,
        "timer_rego_query_eval_ns": 19625,
        "timer_server_handler_ns": 173291
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "7b5c44e5-6f90-46c1-b5e6-beb5b1feeff3",
      "quando": "2026-12-13T02:37:43.553786958Z",
      "caminho": "lab/api",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": null,
      "resultado": {
        "allow": false,
        "decisao": {
          "allow": false,
          "motivos": []
        },
        "motivos": [],
        "papeis": [],
        "permissoes": {
          "cliente": [
            "GET",
            "POST"
          ],
          "gerente": [
            "DELETE",
            "GET",
            "POST"
          ],
          "vendedor": [
            "DELETE",
            "GET",
            "POST"
          ]
        }
      },
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 0,
        "timer_rego_external_resolve_ns": 167,
        "timer_rego_input_parse_ns": 333,
        "timer_rego_query_compile_ns": 77500,
        "timer_rego_query_eval_ns": 95125,
        "timer_server_handler_ns": 253583
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "e7cc480c-9c6e-4e5d-8e04-d453fa5f6516",
      "quando": "2026-12-13T02:37:43.551940667Z",
      "caminho": "lab/bundle",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": null,
      "resultado": {
        "departamentos": {
          "ana": "gerencia",
          "bruno": "vendas"
        },
        "estoque": {
          "bone": 5,
          "camiseta": 30,
          "caneca": 0
        },
        "loja": {
          "desconto": 0,
          "frete_gratis": false,
          "itens_sem_estoque": [],
          "parametros": {
            "cupons": [
              "BEMVINDO"
            ],
            "desconto_cupom": 5,
            "desconto_vip": 10,
            "frete_gratis_acima": 200,
            "limite_pedido": 5000
          },
          "pode_finalizar": false,
          "resumo": {
            "desconto": 0,
            "frete_gratis": false,
            "itens_sem_estoque": [],
            "pode_finalizar": false
          }
        },
        "loja_test": {
          "camiseta": {
            "quantidade": 2,
            "sku": "camiseta"
          },
          "caneca": {
            "quantidade": 1,
            "sku": "caneca"
          },
          "test_cliente_vip_tem_frete_gratis": true,
          "test_desconto_vip": true,
          "test_estoque_vem_dos_dados_do_bundle": true,
          "test_frete_gratis_acima_do_minimo": true,
          "test_item_sem_estoque": true,
          "test_nao_finaliza_sem_estoque": true,
          "test_pode_finalizar_com_estoque": true,
          "test_sem_desconto": true,
          "test_sem_frete_gratis_abaixo_do_minimo": true
        },
        "parametros": {
          "cupons": [
            "BEMVINDO"
          ],
          "desconto_cupom": 5,
          "desconto_vip": 10,
          "frete_gratis_acima": 200,
          "limite_pedido": 5000
        }
      },
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 0,
        "timer_rego_external_resolve_ns": 167,
        "timer_rego_input_parse_ns": 375,
        "timer_rego_query_compile_ns": 55708,
        "timer_rego_query_eval_ns": 198000,
        "timer_server_handler_ns": 320459
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "f5966533-8748-4a64-8003-62344dc6f87d",
      "quando": "2026-12-13T02:37:43.550496Z",
      "caminho": "lab/dados",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": null,
      "resultado": {
        "departamentos": {
          "ana": "gerencia",
          "bruno": "vendas"
        },
        "horario": {
          "fim": 18,
          "inicio": 8
        },
        "log": {
          "mascarar": false
        },
        "pedidos": {
          "101": {
            "departamento": "vendas",
            "dono": "carla",
            "status": "pago",
            "valor": 250.0
          },
          "102": {
            "departamento": "suporte",
            "dono": "carla",
            "status": "enviado",
            "valor": 89.9
          },
          "103": {
            "departamento": "vendas",
            "dono": "diego",
            "status": "pago",
            "valor": 1200.0
          },
          "104": {
            "departamento": "financeiro",
            "dono": "elisa",
            "status": "aberto",
            "valor": 430.0
          },
          "105": {
            "departamento": "suporte",
            "dono": "bruno",
            "status": "pago",
            "valor": 75.5
          },
          "106": {
            "departamento": "financeiro",
            "dono": "diego",
            "status": "cancelado",
            "valor": 980.0
          },
          "107": {
            "departamento": "vendas",
            "dono": "carla",
            "status": "aberto",
            "valor": 42.0
          },
          "108": {
            "departamento": "vendas",
            "dono": "elisa",
            "status": "enviado",
            "valor": 310.0
          }
        }
      },
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_external_resolve_ns": 250,
        "timer_rego_input_parse_ns": 584,
        "timer_rego_query_eval_ns": 14250,
        "timer_server_handler_ns": 35708
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "7f1822cf-c6fa-4a9b-8ea2-a7a3c5018e22",
      "quando": "2026-12-13T02:37:43.544286Z",
      "caminho": "lab/jwt/decisao",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "authorization": "Bearer eyJr••••",
        "caminho": [
          "pedidos",
          "101"
        ],
        "metodo": "GET"
      },
      "resultado": {
        "allow": true,
        "kid": "lab-20261212-7841-1",
        "motivos": [],
        "papeis": [
          "vendedor"
        ],
        "usuario": "bruno",
        "valido": true
      },
      "removidos": [],
      "metricas": {
        "counter_rego_builtin_http_send_network_requests": 1,
        "counter_server_query_cache_hit": 0,
        "timer_rego_builtin_http_send_ns": 2427042,
        "timer_rego_external_resolve_ns": 250,
        "timer_rego_input_parse_ns": 62041,
        "timer_rego_query_compile_ns": 51875,
        "timer_rego_query_eval_ns": 2977708,
        "timer_server_handler_ns": 3178042
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "afb6a66d-26dd-4c04-90e3-71c27fcd5659",
      "quando": "2026-12-13T02:37:43.523472667Z",
      "caminho": "lab/api/decisao",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "caminho": [
          "pedidos",
          "103"
        ],
        "hora": 10,
        "metodo": "GET",
        "senha": "s3cr3ta-da-carla",
        "usuario": {
          "nome": "carla",
          "papeis": [
            "cliente"
          ]
        }
      },
      "resultado": {
        "allow": false,
        "motivos": [
          "dono: o pedido 103 é de diego, não de carla"
        ]
      },
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_external_resolve_ns": 292,
        "timer_rego_input_parse_ns": 58541,
        "timer_rego_query_eval_ns": 437625,
        "timer_server_handler_ns": 524541
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "d6d1f76b-e94d-4601-a3c6-95bd7d114245",
      "quando": "2026-12-13T02:37:43.514470042Z",
      "caminho": "lab/dados",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": null,
      "resultado": {
        "departamentos": {
          "ana": "gerencia",
          "bruno": "vendas"
        },
        "horario": {
          "fim": 18,
          "inicio": 8
        },
        "log": {
          "mascarar": false
        },
        "pedidos": {
          "101": {
            "departamento": "vendas",
            "dono": "carla",
            "status": "pago",
            "valor": 250.0
          },
          "102": {
            "departamento": "suporte",
            "dono": "carla",
            "status": "enviado",
            "valor": 89.9
          },
          "103": {
            "departamento": "vendas",
            "dono": "diego",
            "status": "pago",
            "valor": 1200.0
          },
          "104": {
            "departamento": "financeiro",
            "dono": "elisa",
            "status": "aberto",
            "valor": 430.0
          },
          "105": {
            "departamento": "suporte",
            "dono": "bruno",
            "status": "pago",
            "valor": 75.5
          },
          "106": {
            "departamento": "financeiro",
            "dono": "diego",
            "status": "cancelado",
            "valor": 980.0
          },
          "107": {
            "departamento": "vendas",
            "dono": "carla",
            "status": "aberto",
            "valor": 42.0
          },
          "108": {
            "departamento": "vendas",
            "dono": "elisa",
            "status": "enviado",
            "valor": 310.0
          }
        }
      },
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_external_resolve_ns": 250,
        "timer_rego_input_parse_ns": 959,
        "timer_rego_query_eval_ns": 12667,
        "timer_server_handler_ns": 40708
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "efcd7bbe-c3ea-411b-a38d-02645b5ae17a",
      "quando": "2026-12-13T02:37:43.502177833Z",
      "caminho": "lab/rego/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "acao": "ler",
        "pedido": {
          "itens": [
            {
              "disponivel": 10,
              "quantidade": 2,
              "sku": "camiseta"
            },
            {
              "disponivel": 0,
              "quantidade": 1,
              "sku": "caneca"
            }
          ]
        },
        "usuario": {
          "nome": "bruno",
          "papel": "vendedor"
        }
      },
      "resultado": true,
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 1,
        "timer_rego_input_parse_ns": 121208,
        "timer_rego_query_eval_ns": 39042,
        "timer_server_handler_ns": 190667
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "4a129e70-590c-4fb7-8020-e3522c5a8fe6",
      "quando": "2026-12-13T02:37:43.475157333Z",
      "caminho": "lab/dados",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": null,
      "resultado": {
        "departamentos": {
          "ana": "gerencia",
          "bruno": "vendas"
        },
        "horario": {
          "fim": 18,
          "inicio": 8
        },
        "log": {
          "mascarar": false
        },
        "pedidos": {
          "101": {
            "departamento": "vendas",
            "dono": "carla",
            "status": "pago",
            "valor": 250.0
          },
          "102": {
            "departamento": "suporte",
            "dono": "carla",
            "status": "enviado",
            "valor": 89.9
          },
          "103": {
            "departamento": "vendas",
            "dono": "diego",
            "status": "pago",
            "valor": 1200.0
          },
          "104": {
            "departamento": "financeiro",
            "dono": "elisa",
            "status": "aberto",
            "valor": 430.0
          },
          "105": {
            "departamento": "suporte",
            "dono": "bruno",
            "status": "pago",
            "valor": 75.5
          },
          "106": {
            "departamento": "financeiro",
            "dono": "diego",
            "status": "cancelado",
            "valor": 980.0
          },
          "107": {
            "departamento": "vendas",
            "dono": "carla",
            "status": "aberto",
            "valor": 42.0
          },
          "108": {
            "departamento": "vendas",
            "dono": "elisa",
            "status": "enviado",
            "valor": 310.0
          }
        }
      },
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 0,
        "timer_rego_external_resolve_ns": 208,
        "timer_rego_input_parse_ns": 791,
        "timer_rego_query_compile_ns": 55167,
        "timer_rego_query_eval_ns": 11083,
        "timer_server_handler_ns": 150833
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "defec9f5-03a1-413e-8035-ff600e25d2ed",
      "quando": "2026-12-13T02:37:31.378688633Z",
      "caminho": "lab/api/decisao",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {
        "caminho": [
          "pedidos",
          "101"
        ],
        "cartao": "4111111111111111",
        "hora": 20,
        "metodo": "DELETE",
        "usuario": {
          "nome": "bruno",
          "papeis": [
            "vendedor"
          ]
        }
      },
      "resultado": {
        "allow": false,
        "motivos": [
          "horário: cancelar só no horário comercial (8h às 18h); são 20h"
        ]
      },
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 0,
        "timer_rego_external_resolve_ns": 457,
        "timer_rego_input_parse_ns": 102250,
        "timer_rego_query_compile_ns": 60167,
        "timer_rego_query_eval_ns": 241625,
        "timer_server_handler_ns": 495583
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "7174ceec-6c6f-4718-a28d-7487dbe76a4f",
      "quando": "2026-12-13T02:37:31.164092633Z",
      "caminho": "lab/rego/allow",
      "revisoes": {
        "lab": "r1-223728"
      },
      "input": {},
      "resultado": false,
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 0,
        "timer_rego_input_parse_ns": 41542,
        "timer_rego_query_compile_ns": 41250,
        "timer_rego_query_eval_ns": 29625,
        "timer_server_handler_ns": 183667
      },
      "requisitadoPor": "172.18.0.3:59886"
    },
    {
      "decisionId": "da80f249-aeeb-4610-a667-2b58b1facea8",
      "quando": "2026-12-13T02:37:28.704007882Z",
      "caminho": "lab/dados",
      "revisoes": {
        "lab": "r4-223133"
      },
      "input": null,
      "resultado": {
        "departamentos": {
          "ana": "gerencia",
          "bruno": "vendas"
        },
        "horario": {
          "fim": 18,
          "inicio": 8
        },
        "log": {
          "mascarar": false
        },
        "pedidos": {
          "101": {
            "departamento": "vendas",
            "dono": "carla",
            "status": "pago",
            "valor": 250.0
          },
          "102": {
            "departamento": "suporte",
            "dono": "carla",
            "status": "enviado",
            "valor": 89.9
          },
          "103": {
            "departamento": "vendas",
            "dono": "diego",
            "status": "pago",
            "valor": 1200.0
          },
          "104": {
            "departamento": "financeiro",
            "dono": "elisa",
            "status": "aberto",
            "valor": 430.0
          },
          "105": {
            "departamento": "suporte",
            "dono": "bruno",
            "status": "pago",
            "valor": 75.5
          },
          "106": {
            "departamento": "financeiro",
            "dono": "diego",
            "status": "cancelado",
            "valor": 980.0
          },
          "107": {
            "departamento": "vendas",
            "dono": "carla",
            "status": "aberto",
            "valor": 42.0
          },
          "108": {
            "departamento": "vendas",
            "dono": "elisa",
            "status": "enviado",
            "valor": 310.0
          }
        }
      },
      "removidos": [],
      "metricas": {
        "counter_server_query_cache_hit": 0,
        "timer_rego_external_resolve_ns": 208,
        "timer_rego_input_parse_ns": 833,
        "timer_rego_query_compile_ns": 53250,
        "timer_rego_query_eval_ns": 11250,
        "timer_server_handler_ns": 135167
      },
      "requisitadoPor": "172.18.0.3:59886"
    }
  ]
};

const getFiltrosPolitica: PoliticaFiltros = {
  "politica": "# \"Quais pedidos o usuário pode ver?\" sem avaliar pedido por pedido.\n# A Compile API avalia esta política com input.pedido DESCONHECIDO (partial evaluation) e devolve\n# as condições que sobram: elas viram um WHERE para o banco.\npackage lab.filtros\n\n# METADATA\n# description: Pedidos que o usuário pode ver\n# compile:\n#   unknowns: [input.pedido]\nallow if \"gerente\" in input.usuario.papeis\n\n# Vendedor vê os pedidos do seu departamento (dado conhecido: sai como constante no WHERE)\nallow if {\n\t\"vendedor\" in input.usuario.papeis\n\tinput.pedido.departamento == data.lab.dados.departamentos[input.usuario.nome]\n}\n\n# Cliente vê os próprios pedidos\nallow if {\n\t\"cliente\" in input.usuario.papeis\n\tinput.pedido.dono == input.usuario.nome\n}\n",
  "original": "# \"Quais pedidos o usuário pode ver?\" sem avaliar pedido por pedido.\n# A Compile API avalia esta política com input.pedido DESCONHECIDO (partial evaluation) e devolve\n# as condições que sobram: elas viram um WHERE para o banco.\npackage lab.filtros\n\n# METADATA\n# description: Pedidos que o usuário pode ver\n# compile:\n#   unknowns: [input.pedido]\nallow if \"gerente\" in input.usuario.papeis\n\n# Vendedor vê os pedidos do seu departamento (dado conhecido: sai como constante no WHERE)\nallow if {\n\t\"vendedor\" in input.usuario.papeis\n\tinput.pedido.departamento == data.lab.dados.departamentos[input.usuario.nome]\n}\n\n# Cliente vê os próprios pedidos\nallow if {\n\t\"cliente\" in input.usuario.papeis\n\tinput.pedido.dono == input.usuario.nome\n}\n"
};

const postFiltrosCompilar: Filtro = {
  "usuario": "bruno",
  "consultas": [
    [
      "input.pedido.departamento = \"vendas\""
    ]
  ],
  "where": "WHERE (pedidos.departamento = 'vendas')",
  "sqlNativo": "WHERE pedidos.departamento = E'vendas'",
  "aviso": null,
  "residual": {
    "queries": [
      [
        {
          "index": 0,
          "terms": [
            {
              "type": "ref",
              "value": [
                {
                  "type": "var",
                  "value": "eq"
                }
              ]
            },
            {
              "type": "ref",
              "value": [
                {
                  "type": "var",
                  "value": "input"
                },
                {
                  "type": "string",
                  "value": "pedido"
                },
                {
                  "type": "string",
                  "value": "departamento"
                }
              ]
            },
            {
              "type": "string",
              "value": "vendas"
            }
          ]
        }
      ]
    ]
  },
  "pedidos": [
    {
      "id": "101",
      "dono": "carla",
      "departamento": "vendas",
      "valor": 250.0,
      "status": "pago",
      "peloFiltro": true,
      "individual": true
    },
    {
      "id": "102",
      "dono": "carla",
      "departamento": "suporte",
      "valor": 89.9,
      "status": "enviado",
      "peloFiltro": false,
      "individual": false
    },
    {
      "id": "103",
      "dono": "diego",
      "departamento": "vendas",
      "valor": 1200.0,
      "status": "pago",
      "peloFiltro": true,
      "individual": true
    },
    {
      "id": "104",
      "dono": "elisa",
      "departamento": "financeiro",
      "valor": 430.0,
      "status": "aberto",
      "peloFiltro": false,
      "individual": false
    },
    {
      "id": "105",
      "dono": "bruno",
      "departamento": "suporte",
      "valor": 75.5,
      "status": "pago",
      "peloFiltro": false,
      "individual": false
    },
    {
      "id": "106",
      "dono": "diego",
      "departamento": "financeiro",
      "valor": 980.0,
      "status": "cancelado",
      "peloFiltro": false,
      "individual": false
    },
    {
      "id": "107",
      "dono": "carla",
      "departamento": "vendas",
      "valor": 42.0,
      "status": "aberto",
      "peloFiltro": true,
      "individual": true
    },
    {
      "id": "108",
      "dono": "elisa",
      "departamento": "vendas",
      "valor": 310.0,
      "status": "enviado",
      "peloFiltro": true,
      "individual": true
    }
  ],
  "confere": true
};

const getOpenfga: EstadoOpenFga = {
  "storeId": "01M9PKMDMH8M3YPDDE39SQVAXR",
  "modeloId": "01M9PKMDMNX88WG07EJDAPK1BY",
  "dsl": "model\n  schema 1.1\n\n# Pessoas da loja\ntype user\n\n# Pastas: o que vale para a pasta vale para o que está dentro dela (herança pelo \"parent\")\ntype folder\n  relations\n    define parent: [folder]\n    define owner: [user]\n    define editor: [user] or owner or editor from parent\n    define viewer: [user] or editor or viewer from parent\n\n# Documentos: dono, editores e leitores diretos, mais o que vier da pasta\ntype document\n  relations\n    define parent: [folder]\n    define owner: [user]\n    define editor: [user] or owner or editor from parent\n    define viewer: [user] or editor or viewer from parent\n",
  "tuplas": [
    {
      "user": "user:ana",
      "relation": "owner",
      "object": "folder:loja"
    },
    {
      "user": "folder:loja",
      "relation": "parent",
      "object": "folder:financeiro"
    },
    {
      "user": "folder:financeiro",
      "relation": "parent",
      "object": "document:balanco"
    },
    {
      "user": "folder:loja",
      "relation": "parent",
      "object": "document:relatorio"
    },
    {
      "user": "user:bruno",
      "relation": "editor",
      "object": "document:relatorio"
    },
    {
      "user": "folder:loja",
      "relation": "parent",
      "object": "document:catalogo"
    },
    {
      "user": "user:carla",
      "relation": "viewer",
      "object": "document:catalogo"
    },
    {
      "user": "user:carla",
      "relation": "viewer",
      "object": "folder:financeiro"
    }
  ]
};

const postOpenfgaCheck: CheckFga = {
  "permitido": true
};

const postOpenfgaExpand: ExpansaoFga = {
  "arvore": {
    "root": {
      "name": "document:balanco#viewer",
      "union": {
        "nodes": [
          {
            "name": "document:balanco#viewer",
            "leaf": {
              "users": {
                "users": []
              }
            }
          },
          {
            "name": "document:balanco#viewer",
            "leaf": {
              "computed": {
                "userset": "document:balanco#editor"
              }
            }
          },
          {
            "name": "document:balanco#viewer",
            "leaf": {
              "tupleToUserset": {
                "tupleset": "document:balanco#parent",
                "computed": [
                  {
                    "userset": "folder:financeiro#viewer"
                  }
                ]
              }
            }
          }
        ]
      }
    }
  },
  "linhas": [
    "document:balanco#viewer",
    "  ∪ diretos: —",
    "  ∪ quem tem document:balanco#editor",
    "    document:balanco#editor",
    "      ∪ diretos: —",
    "      ∪ quem tem document:balanco#owner",
    "        document:balanco#owner",
    "          ∪ diretos: —",
    "      ∪ via document:balanco#parent: folder:financeiro#editor",
    "        folder:financeiro#editor",
    "          ∪ diretos: —",
    "          ∪ quem tem folder:financeiro#owner",
    "            folder:financeiro#owner",
    "              ∪ diretos: —",
    "          ∪ via folder:financeiro#parent: folder:loja#editor",
    "            folder:loja#editor",
    "              ∪ diretos: —",
    "              ∪ quem tem folder:loja#owner",
    "                folder:loja#owner",
    "                  ∪ diretos: user:ana",
    "              ∪ via folder:loja#parent: — (sem pai)",
    "  ∪ via document:balanco#parent: folder:financeiro#viewer",
    "    folder:financeiro#viewer",
    "      ∪ diretos: user:carla",
    "      ∪ quem tem folder:financeiro#editor",
    "        folder:financeiro#editor  (já expandido acima)",
    "      ∪ via folder:financeiro#parent: folder:loja#viewer",
    "        folder:loja#viewer",
    "          ∪ diretos: —",
    "          ∪ quem tem folder:loja#editor",
    "            folder:loja#editor  (já expandido acima)",
    "          ∪ via folder:loja#parent: — (sem pai)"
  ]
};

const postConsole: Console = {
  "status": 200,
  "resposta": {
    "decision_id": "45c62f9e-c749-4251-8d82-7c21fc74bb73",
    "result": {
      "departamentos": {
        "ana": "gerencia",
        "bruno": "vendas"
      },
      "horario": {
        "fim": 18,
        "inicio": 8
      },
      "log": {
        "mascarar": false
      },
      "pedidos": {
        "101": {
          "departamento": "vendas",
          "dono": "carla",
          "status": "pago",
          "valor": 250.0
        },
        "102": {
          "departamento": "suporte",
          "dono": "carla",
          "status": "enviado",
          "valor": 89.9
        },
        "103": {
          "departamento": "vendas",
          "dono": "diego",
          "status": "pago",
          "valor": 1200.0
        },
        "104": {
          "departamento": "financeiro",
          "dono": "elisa",
          "status": "aberto",
          "valor": 430.0
        },
        "105": {
          "departamento": "suporte",
          "dono": "bruno",
          "status": "pago",
          "valor": 75.5
        },
        "106": {
          "departamento": "financeiro",
          "dono": "diego",
          "status": "cancelado",
          "valor": 980.0
        },
        "107": {
          "departamento": "vendas",
          "dono": "carla",
          "status": "aberto",
          "valor": 42.0
        },
        "108": {
          "departamento": "vendas",
          "dono": "elisa",
          "status": "enviado",
          "valor": 310.0
        }
      }
    }
  },
  "erro": null
};

export const CHAMADA_EXEMPLO: Chamada = {
  "alvo": "OPA",
  "cli": "curl -s 'http://localhost:28181/health?bundles'",
  "metodo": "GET",
  "caminho": "/health?bundles",
  "status": 200,
  "duracaoMs": 2.3,
  "identidade": "anônimo (--authentication=off)",
  "cabecalhos": [],
  "corpo": null,
  "resposta": "{}",
  "erro": null
};

export const RESPOSTAS: Record<string, unknown> = {
  'GET /v1/sistema/saude': getSistemaSaude,
  'GET /v1/sistema/status': getSistemaStatus,
  'GET /v1/sistema/credenciais': getSistemaCredenciais,
  'POST /v1/sistema/preparar': postSistemaPreparar,
  'GET /v1/rego/politica': getRegoPolitica,
  'POST /v1/rego/avaliar': postRegoAvaliar,
  'GET /v1/api/cenario': getApiCenario,
  'POST /v1/api/decisao': postApiDecisao,
  'GET /v1/emissor/chaves': getEmissorChaves,
  'POST /v1/emissor/tokens': postEmissorTokens,
  'POST /v1/jwt/avaliar': postJwtAvaliar,
  'GET /v1/dados': getDados,
  'POST /v1/dados/comparar': postDadosComparar,
  'GET /v1/bundle': getBundle,
  'POST /v1/bundle/avaliar': postBundleAvaliar,
  'POST /v1/testes/executar': postTestesExecutar,
  'POST /v1/testes/check': postTestesCheck,
  'POST /v1/testes/fmt': postTestesFmt,
  'GET /v1/decisoes': getDecisoes,
  'GET /v1/filtros/politica': getFiltrosPolitica,
  'POST /v1/filtros/compilar': postFiltrosCompilar,
  'GET /v1/openfga': getOpenfga,
  'POST /v1/openfga/check': postOpenfgaCheck,
  'POST /v1/openfga/expand': postOpenfgaExpand,
  'POST /v1/console': postConsole,
};
