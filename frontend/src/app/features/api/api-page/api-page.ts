import { Component, inject, signal } from '@angular/core';
import { CenarioApi, DecidirApi, DecisaoApi } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarJson } from '../../../core/util/formatos';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { ApiApi } from '../api-api';

interface Cenario {
  rotulo: string;
  pedido: DecidirApi;
}

interface DecisaoFeita {
  pedido: DecidirApi;
  decisao: DecisaoApi;
}

/** Os passos do roteiro como botões: cada um preenche o formulário e decide. */
export const CENARIOS: readonly Cenario[] = [
  {
    rotulo: 'carla lê o próprio pedido',
    pedido: { usuario: 'carla', metodo: 'GET', caminho: '/pedidos/101', hora: 10 },
  },
  {
    rotulo: 'carla lê o pedido de outra pessoa',
    pedido: { usuario: 'carla', metodo: 'GET', caminho: '/pedidos/103', hora: 10 },
  },
  {
    rotulo: 'bruno cancela às 20h',
    pedido: { usuario: 'bruno', metodo: 'DELETE', caminho: '/pedidos/101', hora: 20 },
  },
  {
    rotulo: 'bruno cancela às 10h',
    pedido: { usuario: 'bruno', metodo: 'DELETE', caminho: '/pedidos/101', hora: 10 },
  },
  {
    rotulo: 'ana apaga às 23h',
    pedido: { usuario: 'ana', metodo: 'DELETE', caminho: '/pedidos/104', hora: 23 },
  },
];

@Component({
  selector: 'app-api-page',
  imports: [PaginaCabecalho, TabelaEndpoints],
  templateUrl: './api-page.html',
  host: { class: 'pagina', 'data-tipo': 'rbac' },
})
export class ApiPage {
  private readonly api = inject(ApiApi);

  protected readonly cenario = signal<CenarioApi | null>(null);
  protected readonly usuario = signal('carla');
  protected readonly metodo = signal('GET');
  protected readonly caminho = signal('/pedidos/101');
  protected readonly hora = signal(10);
  protected readonly senha = signal('');
  protected readonly explicar = signal(false);
  protected readonly proveniencia = signal(false);
  protected readonly ultima = signal<DecisaoFeita | null>(null);
  protected readonly historico = signal<DecisaoFeita[]>([]);
  protected readonly ocupado = signal(false);
  protected readonly erro = signal<string | null>(null);

  protected readonly cenarios = CENARIOS;
  protected readonly metodos = ['GET', 'POST', 'PUT', 'DELETE'];
  protected readonly formatarJson = formatarJson;

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'POST /v1/data/lab/api/decisao',
      cli: 'curl -s -X POST http://localhost:28181/v1/data/lab/api/decisao -d \'{"input":{"metodo":"GET","caminho":["pedidos","101"],"usuario":{"nome":"carla","papeis":["cliente"]},"hora":10}}\'',
      descricao: 'Decisão completa: allow e motivos[] (as mensagens de negação).',
    },
    {
      endpoint: 'GET /v1/data/lab/dados',
      cli: 'curl -s http://localhost:28181/v1/data/lab/dados',
      descricao:
        'Os dados que a política consulta além do input: departamentos, horário e pedidos.',
    },
    {
      endpoint: '?explain=full · ?provenance=true',
      cli: "curl -s -X POST 'http://localhost:28181/v1/data/lab/api/decisao?explain=full&pretty=true' -d @input.json",
      descricao: 'Trace da avaliação e a revisão do bundle que estava ativa.',
    },
  ];

  constructor() {
    this.api.cenario().subscribe({
      next: (r) => this.cenario.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected usarCenario(c: Cenario): void {
    this.usuario.set(c.pedido.usuario);
    this.metodo.set(c.pedido.metodo);
    this.caminho.set(c.pedido.caminho);
    this.hora.set(c.pedido.hora);
    this.decidir();
  }

  protected decidir(): void {
    const pedido: DecidirApi = {
      usuario: this.usuario(),
      metodo: this.metodo(),
      caminho: this.caminho().trim(),
      hora: this.hora(),
      senha: this.senha() || null,
      explicar: this.explicar(),
      proveniencia: this.proveniencia(),
    };
    this.ocupado.set(true);
    this.erro.set(null);
    this.api.decidir(pedido).subscribe({
      next: (r) => {
        const feita = { pedido, decisao: r.dados };
        this.ultima.set(feita);
        this.historico.update((h) => [feita, ...h].slice(0, 10));
        this.ocupado.set(false);
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.ocupado.set(false);
      },
    });
  }

  protected texto(evento: Event): string {
    return (evento.target as HTMLInputElement).value;
  }

  protected marcado(evento: Event): boolean {
    return (evento.target as HTMLInputElement).checked;
  }
}
