import { Component, computed, inject, signal } from '@angular/core';
import { ChavesEmissor, DecisaoJwt, TokenEmitido } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarData, formatarJson } from '../../../core/util/formatos';
import { criarRelogio, segundosAte } from '../../../core/util/relogio';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { JwtApi } from '../jwt-api';

const PAPEIS: Record<string, string> = { ana: 'gerente', bruno: 'vendedor', carla: 'cliente' };

/** Separa um JWT nas três partes, para colorir cabeçalho, payload e assinatura. */
export function partesJwt(
  token: string,
): { cabecalho: string; payload: string; assinatura: string } | null {
  const partes = token.trim().split('.');
  if (partes.length !== 3) return null;
  return { cabecalho: partes[0], payload: partes[1], assinatura: partes[2] };
}

@Component({
  selector: 'app-jwt-page',
  imports: [PaginaCabecalho, TabelaEndpoints],
  templateUrl: './jwt-page.html',
  styles: `
    .jwt {
      word-break: break-all;
      font-family: var(--fonte-mono);
      font-size: 0.8rem;
      padding: 10px;
      border-radius: var(--raio);
      background: var(--superficie-2);
    }
    .jwt__cabecalho {
      color: var(--t-decisao);
    }
    .jwt__payload {
      color: var(--t-jwt);
    }
    .jwt__assinatura {
      color: var(--t-bundle);
    }
  `,
  host: { class: 'pagina', 'data-tipo': 'jwt' },
})
export class JwtPage {
  private readonly api = inject(JwtApi);
  private readonly agora = criarRelogio();

  protected readonly chaves = signal<ChavesEmissor | null>(null);
  protected readonly usuario = signal('bruno');
  protected readonly aud = signal('lab-api');
  protected readonly ttl = signal(300);
  protected readonly emitido = signal<TokenEmitido | null>(null);
  protected readonly token = signal('');
  protected readonly metodo = signal('GET');
  protected readonly caminho = signal('/pedidos/101');
  protected readonly decisao = signal<DecisaoJwt | null>(null);
  protected readonly ocupado = signal(false);
  protected readonly erro = signal<string | null>(null);

  protected readonly formatarJson = formatarJson;
  protected readonly formatarData = formatarData;
  protected readonly partes = computed(() => partesJwt(this.token()));
  protected readonly restante = computed(() => {
    const e = this.emitido();
    return e ? segundosAte(e.expiraEm, this.agora()) : null;
  });

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'POST /v1/emissor/tokens (backend)',
      cli: 'curl -s -X POST http://localhost:28380/v1/emissor/tokens -H \'Content-Type: application/json\' -d \'{"usuario":"bruno","papeis":["vendedor"]}\'',
      descricao: 'Mini-emissor do lab: assina com RS256 e claims no layout do Keycloak.',
    },
    {
      endpoint: 'GET /v1/emissor/jwks.json (backend)',
      cli: 'curl -s http://localhost:28380/v1/emissor/jwks.json',
      descricao: 'Chaves públicas que o OPA busca por http.send (guardadas em cache por 60 s).',
    },
    {
      endpoint: 'POST /v1/data/lab/jwt/decisao',
      cli: 'curl -s -X POST http://localhost:28181/v1/data/lab/jwt/decisao -d \'{"input":{"authorization":"Bearer eyJ…"}}\'',
      descricao: 'O OPA confere assinatura, exp, iss e aud e decide pelos papéis do token.',
    },
  ];

  constructor() {
    this.carregarChaves();
  }

  private carregarChaves(): void {
    this.api.chaves().subscribe({
      next: (r) => this.chaves.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected emitir(): void {
    const usuario = this.usuario();
    this.ocupado.set(true);
    this.erro.set(null);
    this.api
      .emitir({
        usuario,
        papeis: [PAPEIS[usuario] ?? 'cliente'],
        aud: this.aud().trim() || null,
        ttlSegundos: this.ttl(),
      })
      .subscribe({
        next: (r) => {
          this.emitido.set(r.dados);
          this.token.set(r.dados.token);
          this.decisao.set(null);
          this.ocupado.set(false);
        },
        error: (e) => {
          this.erro.set(mensagemDeErro(e));
          this.ocupado.set(false);
        },
      });
  }

  protected avaliar(): void {
    this.ocupado.set(true);
    this.erro.set(null);
    this.api
      .avaliar({
        token: this.token().trim(),
        metodo: this.metodo(),
        caminho: this.caminho().trim(),
      })
      .subscribe({
        next: (r) => {
          this.decisao.set(r.dados);
          this.ocupado.set(false);
        },
        error: (e) => {
          this.decisao.set(null);
          this.erro.set(mensagemDeErro(e));
          this.ocupado.set(false);
        },
      });
  }

  /** Troca um caractere da assinatura: o token continua bem formado, mas a assinatura não confere. */
  protected adulterar(): void {
    const p = this.partes();
    if (!p) return;
    const trocado = (p.assinatura[0] === 'A' ? 'B' : 'A') + p.assinatura.slice(1);
    this.token.set(`${p.cabecalho}.${p.payload}.${trocado}`);
  }

  protected rotacionar(): void {
    this.ocupado.set(true);
    this.api.rotacionar().subscribe({
      next: (r) => {
        this.chaves.set(r.dados);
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
}
