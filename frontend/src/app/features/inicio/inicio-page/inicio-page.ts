import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { Credenciais, Preparacao, SituacaoPasso, Status } from '../../../core/api/modelos';
import { ServidorStatus } from '../../../core/api/servidor-status';
import { MODULOS } from '../../../core/modulos';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarData } from '../../../core/util/formatos';
import { BotaoCopiar } from '../../../shared/ui/botao-copiar/botao-copiar';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { TipoTag } from '../../../shared/ui/tipo-tag/tipo-tag';
import { VisorJson } from '../../../shared/ui/visor-json/visor-json';
import { SistemaApi } from '../sistema-api';

const ROTULO_SITUACAO: Record<SituacaoPasso, string> = {
  CRIADO: 'criado',
  JA_EXISTIA: 'já existia',
  ATUALIZADO: 'atualizado',
};

@Component({
  selector: 'app-inicio-page',
  imports: [PaginaCabecalho, TabelaEndpoints, TipoTag, RouterLink, BotaoCopiar, VisorJson],
  templateUrl: './inicio-page.html',
  styleUrl: './inicio-page.scss',
  host: { class: 'pagina', 'data-tipo': 'sistema' },
})
export class InicioPage {
  private readonly api = inject(SistemaApi);
  private readonly servidor = inject(ServidorStatus);

  protected readonly modulos = MODULOS.filter((m) => m.rota !== '');
  protected readonly status = signal<Status | null>(null);
  protected readonly carregando = signal(false);
  protected readonly ocupado = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly preparacao = signal<{ titulo: string; dados: Preparacao } | null>(null);
  protected readonly confirmandoRecriar = signal(false);
  protected readonly credenciais = signal<Credenciais | null>(null);

  protected readonly rotuloSituacao = ROTULO_SITUACAO;
  protected readonly formatarData = formatarData;

  protected readonly resumoPreparacao = computed(() => {
    const p = this.preparacao();
    if (!p) return null;
    const contar = (s: SituacaoPasso) => p.dados.passos.filter((x) => x.situacao === s).length;
    return {
      criados: contar('CRIADO'),
      atualizados: contar('ATUALIZADO'),
      existiam: contar('JA_EXISTIA'),
    };
  });

  /** Políticas pela API (lab-*) separadas dos módulos que vieram no bundle (lab/...). */
  protected readonly politicas = computed(() => {
    const lista = this.status()?.opa.politicas ?? [];
    return {
      api: lista.filter((p) => !p.id.includes('/')),
      bundle: lista.filter((p) => p.id.includes('/')),
    };
  });

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'GET /health?bundles',
      cli: "curl -s 'http://localhost:28181/health?bundles'",
      descricao:
        '200 só depois que o bundle foi ativado (500 antes). É o que o badge e o healthcheck usam.',
    },
    {
      endpoint: 'GET /v1/policies',
      cli: "curl -s http://localhost:28181/v1/policies | jq '.result[].id'",
      descricao: 'Módulos Rego carregados: os enviados pela API e os que vieram no bundle.',
    },
    {
      endpoint: 'GET /v1/status',
      cli: 'curl -s http://localhost:28181/v1/status',
      descricao: 'Status dos plugins: revisão ativa do bundle, erros de ativação, decision logs.',
    },
    {
      endpoint: 'GET /v1/config',
      cli: 'curl -s http://localhost:28181/v1/config',
      descricao: 'A configuração ativa (serviços, bundles, chaves de assinatura, decision logs).',
    },
    {
      endpoint: 'GET /stores',
      cli: 'docker run --rm --network opa-lab_default openfga/cli:v0.9.0 store list --api-url http://openfga:38082',
      descricao: 'Stores do OpenFGA. O lab usa o store lab, em memória.',
    },
  ];

  constructor() {
    this.carregar();
    this.api
      .credenciais()
      .subscribe({ next: (r) => this.credenciais.set(r.dados), error: () => undefined });
  }

  protected carregar(): void {
    this.carregando.set(true);
    this.erro.set(null);
    this.api.status().subscribe({
      next: (r) => {
        this.status.set(r.dados);
        this.carregando.set(false);
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.carregando.set(false);
      },
    });
  }

  protected async preparar(): Promise<void> {
    await this.executar('Preparar', () => firstValueFrom(this.api.preparar()));
  }

  protected async recriar(): Promise<void> {
    if (!this.confirmandoRecriar()) {
      this.confirmandoRecriar.set(true);
      return;
    }
    this.confirmandoRecriar.set(false);
    await this.executar('Recriar do zero', () => firstValueFrom(this.api.recriar()));
  }

  private async executar(
    titulo: string,
    acao: () => Promise<{ dados: Preparacao }>,
  ): Promise<void> {
    this.ocupado.set(true);
    this.erro.set(null);
    this.preparacao.set(null);
    try {
      const r = await acao();
      this.preparacao.set({ titulo, dados: r.dados });
      this.carregar();
      this.servidor.verificar();
    } catch (e) {
      this.erro.set(mensagemDeErro(e));
    } finally {
      this.ocupado.set(false);
    }
  }
}
