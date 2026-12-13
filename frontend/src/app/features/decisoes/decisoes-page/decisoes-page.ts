import { Component, computed, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { EventosOpa } from '../../../core/api/eventos-opa';
import { DecisaoApi, DecisaoRecebida } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarData, formatarJson } from '../../../core/util/formatos';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { DecisoesApi } from '../decisoes-api';

/** Junta as decisões lidas do backend com as que chegaram pelo SSE, sem repetir, mais recentes primeiro. */
export function juntarDecisoes(
  aoVivo: readonly DecisaoRecebida[],
  lidas: readonly DecisaoRecebida[],
): DecisaoRecebida[] {
  const vistas = new Set<string>();
  const todas: DecisaoRecebida[] = [];
  for (const d of [...aoVivo, ...lidas]) {
    if (vistas.has(d.decisionId)) continue;
    vistas.add(d.decisionId);
    todas.push(d);
  }
  return todas.sort((a, b) => b.quando.localeCompare(a.quando));
}

/** Resumo de uma linha do resultado: allow + motivos quando é uma decisão da loja. */
export function resumoResultado(resultado: unknown): string {
  if (typeof resultado === 'object' && resultado !== null && 'allow' in resultado) {
    const r = resultado as { allow: boolean; motivos?: string[] };
    return r.allow ? 'permitido' : `negado${r.motivos?.length ? ': ' + r.motivos.join('; ') : ''}`;
  }
  const texto = JSON.stringify(resultado);
  return texto === undefined ? 'indefinido' : texto.length > 80 ? texto.slice(0, 80) + '…' : texto;
}

@Component({
  selector: 'app-decisoes-page',
  imports: [PaginaCabecalho, TabelaEndpoints],
  templateUrl: './decisoes-page.html',
  host: { class: 'pagina', 'data-tipo': 'decisao' },
})
export class DecisoesPage {
  private readonly api = inject(DecisoesApi);
  private readonly eventos = inject(EventosOpa);

  protected readonly lidas = signal<DecisaoRecebida[]>([]);
  protected readonly total = signal(0);
  protected readonly mascaramento = signal(false);
  protected readonly selecionada = signal<string | null>(null);
  protected readonly trace = signal<DecisaoApi | null>(null);
  protected readonly ocupado = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);
  protected readonly conectado = this.eventos.conectado;

  protected readonly formatarData = formatarData;
  protected readonly formatarJson = formatarJson;
  protected readonly resumoResultado = resumoResultado;

  protected readonly decisoes = computed(() =>
    juntarDecisoes(this.eventos.decisoes(), this.lidas()).slice(0, 100),
  );
  protected readonly detalhe = computed(
    () => this.decisoes().find((d) => d.decisionId === this.selecionada()) ?? null,
  );

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'POST /v1/opa/logs (backend)',
      cli: 'curl -sN http://localhost:28380/v1/opa/eventos',
      descricao:
        'Para onde o OPA envia os lotes (JSON com gzip, a cada 5–10 s). O SSE repassa ao navegador.',
    },
    {
      endpoint: 'system.log.mask',
      cli: 'curl -s -X PUT http://localhost:28181/v1/data/lab/dados/log -d \'{"mascarar":true}\'',
      descricao:
        'Regra no bundle que apaga /input/senha e /input/cartao antes do envio; liga por data.lab.dados.log.',
    },
    {
      endpoint: 'system.log.drop',
      cli: 'docker exec opa-lab-opa cat /config/config.yaml',
      descricao: 'Descarta o evento inteiro: aqui, as leituras internas de saúde do backend.',
    },
    {
      endpoint: '?explain=full',
      cli: "curl -s -X POST 'http://localhost:28181/v1/data/lab/api/decisao?explain=full&pretty=true' -d @input.json",
      descricao: 'Trace da avaliação: cada expressão avaliada, onde a regra falhou.',
    },
  ];

  constructor() {
    this.carregar();
  }

  protected carregar(): void {
    this.api.listar().subscribe({
      next: (r) => {
        this.lidas.set(r.dados.decisoes);
        this.total.set(r.dados.total);
        this.mascaramento.set(r.dados.mascaramentoAtivo);
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected alternarMascara(): Promise<void> {
    return this.executar(async () => {
      const r = await firstValueFrom(this.api.mascarar(!this.mascaramento()));
      this.mascaramento.set(r.dados.ativo);
      this.aviso.set(
        r.dados.ativo
          ? 'Máscara ligada: as próximas decisões chegam sem senha e cartão (campo erased).'
          : 'Máscara desligada: senha e cartão voltam a aparecer nos logs.',
      );
    });
  }

  /** Roteiro 1 e 2: três decisões com senha e cartão no input; chegam em lote em 5 a 10 s. */
  protected tresDecisoes(): Promise<void> {
    return this.executar(async () => {
      const base = { senha: 's3cr3ta-da-carla', cartao: '4111111111111111', hora: 10 };
      await firstValueFrom(
        this.api.decidir({ ...base, usuario: 'carla', metodo: 'GET', caminho: '/pedidos/101' }),
      );
      await firstValueFrom(
        this.api.decidir({ ...base, usuario: 'carla', metodo: 'GET', caminho: '/pedidos/103' }),
      );
      await firstValueFrom(
        this.api.decidir({
          ...base,
          usuario: 'bruno',
          metodo: 'DELETE',
          caminho: '/pedidos/101',
          hora: 20,
        }),
      );
      this.aviso.set(
        'Três decisões feitas. O OPA envia o lote em 5 a 10 s: elas aparecem sozinhas na lista.',
      );
    });
  }

  /** Roteiro 3: uma negação com explain=full. */
  protected negacaoComTrace(): Promise<void> {
    return this.executar(async () => {
      const r = await firstValueFrom(
        this.api.decidir({
          usuario: 'carla',
          metodo: 'GET',
          caminho: '/pedidos/103',
          hora: 10,
          explicar: true,
        }),
      );
      this.trace.set(r.dados);
    });
  }

  private async executar(acao: () => Promise<void>): Promise<void> {
    this.ocupado.set(true);
    this.erro.set(null);
    this.aviso.set(null);
    try {
      await acao();
    } catch (e) {
      this.erro.set(mensagemDeErro(e));
    } finally {
      this.ocupado.set(false);
    }
  }
}
