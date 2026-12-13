import { Component, computed, inject, signal } from '@angular/core';
import { Observable, firstValueFrom } from 'rxjs';
import { EstadoOpenFga, ExpansaoFga, Resultado, Tupla } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { OpenFgaApi } from '../openfga-api';

export const TUPLA_ROTEIRO: Tupla = {
  user: 'user:carla',
  relation: 'viewer',
  object: 'folder:financeiro',
};

export function mesmaTupla(a: Tupla, b: Tupla): boolean {
  return a.user === b.user && a.relation === b.relation && a.object === b.object;
}

interface Resposta {
  pergunta: string;
  ok: boolean | null;
  itens: string[];
}

@Component({
  selector: 'app-openfga-page',
  imports: [PaginaCabecalho, TabelaEndpoints],
  templateUrl: './openfga-page.html',
  host: { class: 'pagina', 'data-tipo': 'rebac' },
})
export class OpenFgaPage {
  private readonly api = inject(OpenFgaApi);

  protected readonly estado = signal<EstadoOpenFga | null>(null);
  protected readonly user = signal('user:carla');
  protected readonly relation = signal('viewer');
  protected readonly object = signal('document:balanco');
  protected readonly tipo = signal('document');
  protected readonly resposta = signal<Resposta | null>(null);
  protected readonly expansao = signal<ExpansaoFga | null>(null);
  protected readonly ocupado = signal(false);
  protected readonly erro = signal<string | null>(null);

  protected readonly relacoes = ['owner', 'editor', 'viewer', 'parent'];
  protected readonly temTuplaRoteiro = computed(() =>
    (this.estado()?.tuplas ?? []).some((t) => mesmaTupla(t, TUPLA_ROTEIRO)),
  );

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'POST /stores/{id}/write',
      cli: 'fga tuple write --store-id $STORE user:carla viewer folder:financeiro',
      descricao: 'Grava (writes) ou apaga (deletes) tuplas: usuário, relação, objeto.',
    },
    {
      endpoint: 'POST /stores/{id}/check',
      cli: 'fga query check --store-id $STORE user:carla viewer document:balanco',
      descricao: 'O usuário tem a relação? Segue a herança pelo grafo de tuplas.',
    },
    {
      endpoint: 'POST /stores/{id}/list-objects',
      cli: 'fga query list-objects --store-id $STORE user:carla viewer document',
      descricao: 'Todos os objetos de um tipo que o usuário alcança.',
    },
    {
      endpoint: 'POST /stores/{id}/list-users',
      cli: 'fga query list-users --store-id $STORE --object document:balanco --relation viewer --user-filter user',
      descricao: 'Quem tem a relação com o objeto.',
    },
    {
      endpoint: 'POST /stores/{id}/expand',
      cli: 'fga query expand --store-id $STORE viewer document:balanco',
      descricao: 'A árvore de usersets: o "porquê" da resposta (um nível por chamada).',
    },
  ];

  constructor() {
    this.carregar();
  }

  protected carregar(): void {
    this.api.estado().subscribe({
      next: (r) => this.estado.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  private tupla(): Tupla {
    return { user: this.user().trim(), relation: this.relation(), object: this.object().trim() };
  }

  protected escrever(tupla = this.tupla()): Promise<void> {
    return this.executar(async () =>
      this.estado.set((await firstValueFrom(this.api.escrever(tupla))).dados),
    );
  }

  protected remover(tupla: Tupla): Promise<void> {
    return this.executar(async () =>
      this.estado.set((await firstValueFrom(this.api.remover(tupla))).dados),
    );
  }

  protected darViewerACarla(): Promise<void> {
    this.user.set('user:carla');
    this.relation.set('viewer');
    this.object.set('document:balanco');
    return this.escrever(TUPLA_ROTEIRO);
  }

  protected check(): Promise<void> {
    const t = this.tupla();
    return this.perguntar(`check ${t.user} ${t.relation} ${t.object}`, this.api.check(t), (d) => ({
      ok: d.permitido,
      itens: [],
    }));
  }

  protected listarObjetos(): Promise<void> {
    const pedido = { user: this.user().trim(), relation: this.relation(), type: this.tipo() };
    return this.perguntar(
      `list-objects ${pedido.user} ${pedido.relation} ${pedido.type}`,
      this.api.listarObjetos(pedido),
      (d) => ({
        ok: null,
        itens: d.itens,
      }),
    );
  }

  protected listarUsuarios(): Promise<void> {
    const pedido = { object: this.object().trim(), relation: this.relation(), userType: 'user' };
    return this.perguntar(
      `list-users ${pedido.object} ${pedido.relation}`,
      this.api.listarUsuarios(pedido),
      (d) => ({
        ok: null,
        itens: d.itens,
      }),
    );
  }

  protected expandir(): Promise<void> {
    return this.executar(async () => {
      const r = await firstValueFrom(
        this.api.expandir({ relation: this.relation(), object: this.object().trim() }),
      );
      this.expansao.set(r.dados);
    });
  }

  private perguntar<T>(
    pergunta: string,
    chamada: Observable<Resultado<T>>,
    ler: (d: T) => Omit<Resposta, 'pergunta'>,
  ): Promise<void> {
    return this.executar(async () => {
      const r = await firstValueFrom(chamada);
      this.resposta.set({ pergunta, ...ler(r.dados) });
    });
  }

  private async executar(acao: () => Promise<void>): Promise<void> {
    this.ocupado.set(true);
    this.erro.set(null);
    try {
      await acao();
    } catch (e) {
      this.erro.set(mensagemDeErro(e));
    } finally {
      this.ocupado.set(false);
    }
  }

  protected texto(evento: Event): string {
    return (evento.target as HTMLInputElement).value;
  }
}
