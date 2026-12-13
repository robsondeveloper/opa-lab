import { Component, input } from '@angular/core';

export interface EndpointDoc {
  /** Método + caminho no OPA ou no OpenFGA, ex.: "POST /v1/data/lab/api/decisao". */
  endpoint: string;
  /** Equivalente na linha de comando, ex.: "opa eval -d politica.rego 'data.lab.rego.allow'". */
  cli: string;
  descricao: string;
}

/** Tabela "Endpoints usados nesta página", presente em todas as páginas. */
@Component({
  selector: 'app-tabela-endpoints',
  template: `
    <h3>Endpoints usados nesta página</h3>
    <div class="rolagem-x">
      <table class="tabela">
        <thead>
          <tr>
            <th scope="col">Endpoint</th>
            <th scope="col">Linha de comando</th>
            <th scope="col">O que faz</th>
          </tr>
        </thead>
        <tbody>
          @for (item of endpoints(); track item.endpoint) {
            <tr>
              <td>
                <code>{{ item.endpoint }}</code>
              </td>
              <td>
                <code class="cli">{{ item.cli }}</code>
              </td>
              <td>{{ item.descricao }}</td>
            </tr>
          }
        </tbody>
      </table>
    </div>
  `,
  styles: `
    :host {
      display: grid;
      gap: 8px;
    }
    .tabela {
      font-size: 0.82rem;
    }
    .tabela td,
    .tabela th {
      padding: 6px 6px;
    }
    code {
      word-break: break-word;
    }
    .cli {
      color: var(--tinta-2);
    }
  `,
})
export class TabelaEndpoints {
  readonly endpoints = input.required<readonly EndpointDoc[]>();
}
