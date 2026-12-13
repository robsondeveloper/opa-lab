import { Component, inject, signal } from '@angular/core';
import { AlvoConsole, Console, ConsoleRequest } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { faixaStatus, formatarJson } from '../../../core/util/formatos';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { ConsoleApi } from '../console-api';

interface Exemplo {
  rotulo: string;
  pedido: ConsoleRequest;
}

export const EXEMPLOS: readonly Exemplo[] = [
  {
    rotulo: 'Todo data.lab',
    pedido: { alvo: 'OPA', metodo: 'GET', caminho: '/v1/data/lab?pretty=true' },
  },
  {
    rotulo: 'Consulta ad hoc',
    pedido: {
      alvo: 'OPA',
      metodo: 'POST',
      caminho: '/v1/query',
      corpo: '{\n  "query": "some id, p in data.lab.dados.pedidos; p.valor > 400"\n}',
    },
  },
  {
    rotulo: 'Políticas carregadas',
    pedido: { alvo: 'OPA', metodo: 'GET', caminho: '/v1/policies' },
  },
  { rotulo: 'Status do OPA', pedido: { alvo: 'OPA', metodo: 'GET', caminho: '/v1/status' } },
  {
    rotulo: 'Gravar dentro do bundle (recusado)',
    pedido: { alvo: 'OPA', metodo: 'PUT', caminho: '/v1/data/lab/bundle/teste', corpo: '{"x": 1}' },
  },
  { rotulo: 'Stores do OpenFGA', pedido: { alvo: 'OPENFGA', metodo: 'GET', caminho: '/stores' } },
  {
    rotulo: 'Tuplas do store lab',
    pedido: { alvo: 'OPENFGA', metodo: 'POST', caminho: '/stores/{store}/read', corpo: '{}' },
  },
];

/** Conferência no navegador antes de enviar: o corpo, se houver, precisa ser JSON (exceto PUT de política). */
export function corpoInvalido(pedido: ConsoleRequest): string | null {
  const corpo = pedido.corpo?.trim();
  if (!corpo || pedido.caminho.startsWith('/v1/policies/')) return null;
  try {
    JSON.parse(corpo);
    return null;
  } catch (e) {
    return `O corpo não é um JSON válido: ${(e as Error).message}`;
  }
}

@Component({
  selector: 'app-console-page',
  imports: [PaginaCabecalho, TabelaEndpoints],
  templateUrl: './console-page.html',
  host: { class: 'pagina', 'data-tipo': 'api' },
})
export class ConsolePage {
  private readonly api = inject(ConsoleApi);

  protected readonly alvo = signal<AlvoConsole>('OPA');
  protected readonly metodo = signal('GET');
  protected readonly caminho = signal('/v1/data/lab?pretty=true');
  protected readonly corpo = signal('');
  protected readonly resposta = signal<Console | null>(null);
  protected readonly ocupado = signal(false);
  protected readonly erro = signal<string | null>(null);

  protected readonly exemplos = EXEMPLOS;
  protected readonly metodos = ['GET', 'POST', 'PUT', 'PATCH', 'DELETE'];
  protected readonly formatarJson = formatarJson;
  protected readonly faixaStatus = faixaStatus;

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'OPA · http://localhost:28181',
      cli: "docker run --rm openpolicyagent/opa:1.23.2 eval '1 + 1'",
      descricao:
        'Sem UI: a API REST é a interface, e o binário opa (eval, test, build, fmt) é o cliente local.',
    },
    {
      endpoint: 'OpenFGA · http://localhost:38082',
      cli: 'docker run --rm --network host openfga/cli:v0.9.0 store list --api-url http://localhost:38082',
      descricao:
        '{store} no caminho vira o id do store lab. O playground do OpenFGA fica desligado.',
    },
  ];

  protected usar(e: Exemplo): void {
    this.alvo.set(e.pedido.alvo);
    this.metodo.set(e.pedido.metodo);
    this.caminho.set(e.pedido.caminho);
    this.corpo.set(e.pedido.corpo ?? '');
  }

  protected trocarAlvo(alvo: AlvoConsole): void {
    this.alvo.set(alvo);
    this.caminho.set(alvo === 'OPA' ? '/v1/data/lab?pretty=true' : '/stores');
    this.metodo.set('GET');
    this.corpo.set('');
  }

  protected enviar(): void {
    const pedido: ConsoleRequest = {
      alvo: this.alvo(),
      metodo: this.metodo(),
      caminho: this.caminho().trim(),
      corpo: this.metodo() === 'GET' || this.metodo() === 'DELETE' ? null : this.corpo() || null,
    };
    const invalido = corpoInvalido(pedido);
    if (invalido) {
      this.erro.set(invalido);
      return;
    }
    this.ocupado.set(true);
    this.erro.set(null);
    this.api.executar(pedido).subscribe({
      next: (r) => {
        this.resposta.set(r.dados);
        this.ocupado.set(false);
      },
      error: (e) => {
        this.resposta.set(null);
        this.erro.set(mensagemDeErro(e));
        this.ocupado.set(false);
      },
    });
  }

  protected texto(evento: Event): string {
    return (evento.target as HTMLInputElement).value;
  }
}
