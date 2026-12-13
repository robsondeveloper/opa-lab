import { Component, inject, signal } from '@angular/core';
import { AvaliacaoRego, EstadoAvaliacao } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { lerInput } from '../../../core/util/entrada-json';
import { formatarJson } from '../../../core/util/formatos';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { VisorJson } from '../../../shared/ui/visor-json/visor-json';
import { RegoApi } from '../rego-api';

export const ROTULO_ESTADO: Record<EstadoAvaliacao, string> = {
  PERMITIDO: 'permitido (true)',
  NEGADO: 'negado (false)',
  INDEFINIDO: 'indefinido (sem result)',
  VALOR: 'valor',
};

@Component({
  selector: 'app-rego-page',
  imports: [PaginaCabecalho, TabelaEndpoints, VisorJson],
  templateUrl: './rego-page.html',
  host: { class: 'pagina', 'data-tipo': 'rego' },
})
export class RegoPage {
  private readonly api = inject(RegoApi);

  protected readonly politica = signal('');
  protected readonly input = signal('');
  protected readonly regra = signal('allow');
  protected readonly original = signal('');
  protected readonly avaliacao = signal<AvaliacaoRego | null>(null);
  protected readonly ocupado = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly rotuloEstado = ROTULO_ESTADO;
  protected readonly formatarJson = formatarJson;

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'PUT /v1/policies/lab-rego',
      cli: 'curl -s -X PUT http://localhost:28181/v1/policies/lab-rego --data-binary @politica.rego',
      descricao: 'Grava (e compila) o módulo. Erro de sintaxe volta 400 com linha e coluna.',
    },
    {
      endpoint: 'POST /v1/data/lab/rego/<regra>?explain=full&metrics=true',
      cli: "curl -s -X POST 'http://localhost:28181/v1/data/lab/rego/allow?explain=full' -d '{\"input\":{...}}'",
      descricao: 'Avalia a regra com o input. Sem result na resposta = indefinido.',
    },
    {
      endpoint: 'opa eval',
      cli: "opa eval -d politica.rego -i input.json 'data.lab.rego.allow' --format pretty",
      descricao: 'A mesma avaliação com o binário, sem servidor (alvo PROCESSO no terminal).',
    },
  ];

  constructor() {
    this.api.politica().subscribe({
      next: (r) => {
        this.politica.set(r.dados.politica);
        this.original.set(r.dados.original);
        this.input.set(formatarJson(r.dados.input));
        this.regra.set(r.dados.regra);
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected avaliar(): void {
    const lido = lerInput(this.input());
    if ('erro' in lido) {
      this.erro.set(lido.erro);
      return;
    }
    this.ocupado.set(true);
    this.erro.set(null);
    this.api
      .avaliar({
        politica: this.politica(),
        input: lido.valor,
        regra: this.regra().trim() || 'allow',
      })
      .subscribe({
        next: (r) => {
          this.avaliacao.set(r.dados);
          this.ocupado.set(false);
        },
        error: (e) => {
          this.avaliacao.set(null);
          this.erro.set(mensagemDeErro(e));
          this.ocupado.set(false);
        },
      });
  }

  protected restaurar(): void {
    this.politica.set(this.original());
  }

  protected texto(evento: Event): string {
    return (evento.target as HTMLTextAreaElement | HTMLInputElement).value;
  }
}
