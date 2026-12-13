import { Component, inject, signal } from '@angular/core';
import { Filtro } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { VisorJson } from '../../../shared/ui/visor-json/visor-json';
import { FiltrosApi } from '../filtros-api';

/** Roteiro 2: regra nova, por departamento, para recompilar e ver o WHERE ganhar um OR. */
export const REGRA_SUPORTE = `
# Vendedor também acompanha os pedidos do suporte que não foram cancelados
allow if {
	"vendedor" in input.usuario.papeis
	input.pedido.departamento == "suporte"
	input.pedido.status != "cancelado"
}
`;

interface Comparado {
  usuario: string;
  filtro: Filtro;
}

@Component({
  selector: 'app-filtros-page',
  imports: [PaginaCabecalho, TabelaEndpoints, VisorJson],
  templateUrl: './filtros-page.html',
  host: { class: 'pagina', 'data-tipo': 'compile' },
})
export class FiltrosPage {
  private readonly api = inject(FiltrosApi);

  protected readonly politica = signal('');
  protected readonly original = signal('');
  /** O texto que está no OPA agora: só reenvia a política quando o editor difere dele. */
  private readonly gravada = signal('');
  protected readonly usuario = signal('bruno');
  protected readonly filtro = signal<Filtro | null>(null);
  protected readonly anteriores = signal<Comparado[]>([]);
  protected readonly ocupado = signal(false);
  protected readonly erro = signal<string | null>(null);

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'POST /v1/compile',
      cli: 'curl -s -X POST http://localhost:28181/v1/compile -d \'{"query":"data.lab.filtros.allow == true","input":{"usuario":{"nome":"bruno","papeis":["vendedor"]}},"unknowns":["input.pedido"]}\'',
      descricao:
        'Partial evaluation: devolve as consultas residuais (o que sobra a decidir sobre input.pedido).',
    },
    {
      endpoint: 'POST /v1/compile/lab/filtros/allow',
      cli: 'curl -s -X POST http://localhost:28181/v1/compile/lab/filtros/allow -H \'Accept: application/vnd.opa.sql.postgresql+json\' -d \'{"input":{"usuario":{"nome":"bruno","papeis":["vendedor"]}}}\'',
      descricao:
        'O mesmo, já traduzido pelo OPA para SQL do PostgreSQL (alvos nativos do OPA 1.x).',
    },
  ];

  constructor() {
    this.api.politica().subscribe({
      next: (r) => {
        this.politica.set(r.dados.politica);
        this.original.set(r.dados.original);
        this.gravada.set(r.dados.politica);
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected compilar(): void {
    const atual = this.filtro();
    this.ocupado.set(true);
    this.erro.set(null);
    const texto = this.politica();
    const editada = texto !== this.gravada();
    this.api.compilar({ usuario: this.usuario(), politica: editada ? texto : null }).subscribe({
      next: (r) => {
        this.gravada.set(texto);
        if (atual)
          this.anteriores.update((a) =>
            [{ usuario: atual.usuario, filtro: atual }, ...a].slice(0, 3),
          );
        this.filtro.set(r.dados);
        this.ocupado.set(false);
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.ocupado.set(false);
      },
    });
  }

  protected adicionarRegra(): void {
    if (!this.politica().includes('"suporte"'))
      this.politica.update((p) => p.trimEnd() + '\n' + REGRA_SUPORTE);
  }

  protected restaurar(): void {
    this.politica.set(this.original());
  }

  protected texto(evento: Event): string {
    return (evento.target as HTMLTextAreaElement).value;
  }
}
