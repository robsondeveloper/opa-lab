import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { EventosOpa } from '../../../core/api/eventos-opa';
import {
  AvaliacaoBundle,
  EstadoBundle,
  ModoPublicacao,
  Publicacao,
} from '../../../core/api/modelos';
import { lerInput } from '../../../core/util/entrada-json';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarData, formatarJson } from '../../../core/util/formatos';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { BundlesApi } from '../bundles-api';

const INPUT_EXEMPLO = {
  cliente: { vip: false },
  pedido: { valor: 250, cupom: 'BEMVINDO', itens: [{ sku: 'camiseta', quantidade: 2 }] },
};

const ROTULO_MODO: Record<ModoPublicacao, string> = {
  NORMAL: 'normal',
  SEM_COMPILAR: 'sem compilar',
  ADULTERADO: 'adulterado',
};

/** Enquanto a revisão publicada não está ativa (e sem erro), consulta o status a cada 2 s. */
const INTERVALO_MS = 2000;
const LIMITE_ESPERA_MS = 40_000;

@Component({
  selector: 'app-bundles-page',
  imports: [PaginaCabecalho, TabelaEndpoints],
  templateUrl: './bundles-page.html',
  host: { class: 'pagina', 'data-tipo': 'bundle' },
})
export class BundlesPage {
  private readonly api = inject(BundlesApi);
  protected readonly eventos = inject(EventosOpa);

  protected readonly estado = signal<EstadoBundle | null>(null);
  protected readonly selecionado = signal('lab/bundle/loja.rego');
  protected readonly conteudo = signal('');
  protected readonly ultimaPublicacao = signal<Publicacao | null>(null);
  protected readonly aguardando = signal(false);
  protected readonly input = signal(formatarJson(INPUT_EXEMPLO));
  protected readonly avaliacao = signal<AvaliacaoBundle | null>(null);
  protected readonly ocupado = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);

  protected readonly rotuloModo = ROTULO_MODO;
  protected readonly formatarData = formatarData;
  protected readonly formatarJson = formatarJson;

  protected readonly arquivo = computed(
    () => this.estado()?.arquivos.find((a) => a.caminho === this.selecionado()) ?? null,
  );
  protected readonly alterado = computed(
    () => this.arquivo() !== null && this.arquivo()?.conteudo !== this.conteudo(),
  );
  protected readonly ativaIgualPublicada = computed(() => {
    const e = this.estado();
    return !!e && !!e.revisaoPublicada && e.revisaoPublicada === e.revisaoAtiva;
  });

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'opa build -b … --signing-key … --revision',
      cli: 'docker run --rm -v "$PWD:/w" -w /w openpolicyagent/opa:1.23.2 build -b bundle --signing-key backend/src/main/resources/chaves/bundle-privada.pem --revision r9 -o lab.tar.gz',
      descricao: 'Compila, assina (.signatures.json) e empacota o bundle com o .manifest.',
    },
    {
      endpoint: 'GET /v1/opa/bundles/lab.tar.gz (backend)',
      cli: 'curl -s -o lab.tar.gz -D - http://localhost:28380/v1/opa/bundles/lab.tar.gz',
      descricao:
        'O que o OPA baixa a cada 10–20 s. Com If-None-Match igual ao ETag, a resposta é 304.',
    },
    {
      endpoint: 'GET /v1/status',
      cli: "curl -s http://localhost:28181/v1/status | jq '.result.bundles.lab'",
      descricao: 'active_revision, última ativação e os erros da última tentativa.',
    },
    {
      endpoint: 'POST /v1/data/lab/bundle/loja/resumo?provenance=true',
      cli: "curl -s -X POST 'http://localhost:28181/v1/data/lab/bundle/loja/resumo?provenance=true' -d '{\"input\":{...}}'",
      descricao: 'A decisão e a revisão do bundle que a tomou.',
    },
  ];

  private timer: ReturnType<typeof setInterval> | null = null;

  constructor() {
    this.carregar(true);
    inject(DestroyRef).onDestroy(() => this.pararEspera());
  }

  protected carregar(trocarConteudo = false): void {
    this.api.estado().subscribe({
      next: (r) => {
        this.estado.set(r.dados);
        if (trocarConteudo) this.conteudo.set(this.arquivo()?.conteudo ?? '');
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected selecionar(caminho: string): void {
    this.selecionado.set(caminho);
    this.conteudo.set(this.arquivo()?.conteudo ?? '');
  }

  protected salvar(): Promise<void> {
    return this.executar(async () => {
      await firstValueFrom(this.api.salvar(this.selecionado(), this.conteudo()));
      this.aviso.set('Salvo no espaço de trabalho. O OPA só vê a mudança depois de publicar.');
      this.carregar();
    });
  }

  protected restaurar(): Promise<void> {
    return this.executar(async () => {
      this.estado.set((await firstValueFrom(this.api.restaurar())).dados);
      this.conteudo.set(this.arquivo()?.conteudo ?? '');
      this.aviso.set('Arquivos originais restaurados (ainda não publicados).');
    });
  }

  protected publicar(modo: ModoPublicacao): Promise<void> {
    return this.executar(async () => {
      if (this.alterado())
        await firstValueFrom(this.api.salvar(this.selecionado(), this.conteudo()));
      const r = await firstValueFrom(this.api.publicar(modo));
      this.ultimaPublicacao.set(r.dados);
      this.aviso.set(r.dados.mensagem);
      this.carregar();
      this.esperarAtivacao(r.dados.revisao);
    });
  }

  /** Acompanha o OPA: para quando a revisão fica ativa, quando ele reporta erro, ou no limite de tempo. */
  private esperarAtivacao(revisao: string): void {
    this.pararEspera();
    this.aguardando.set(true);
    const inicio = Date.now();
    this.timer = setInterval(() => {
      this.api.estado().subscribe({
        next: (r) => {
          this.estado.set(r.dados);
          const recusada =
            (r.dados.status?.erros.length ?? 0) > 0 && r.dados.revisaoAtiva !== revisao;
          if (
            r.dados.revisaoAtiva === revisao ||
            recusada ||
            Date.now() - inicio > LIMITE_ESPERA_MS
          ) {
            this.pararEspera();
          }
        },
        error: () => this.pararEspera(),
      });
    }, INTERVALO_MS);
  }

  private pararEspera(): void {
    if (this.timer) clearInterval(this.timer);
    this.timer = null;
    this.aguardando.set(false);
  }

  protected avaliar(): Promise<void> {
    const lido = lerInput(this.input());
    if ('erro' in lido) {
      this.erro.set(lido.erro);
      return Promise.resolve();
    }
    return this.executar(async () =>
      this.avaliacao.set((await firstValueFrom(this.api.avaliar(lido.valor))).dados),
    );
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

  protected texto(evento: Event): string {
    return (evento.target as HTMLTextAreaElement).value;
  }
}
