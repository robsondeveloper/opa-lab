import { Component, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { ComparacaoFontes, DadosLab, FonteDado } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarDuracao } from '../../../core/util/formatos';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { VisorJson } from '../../../shared/ui/visor-json/visor-json';
import { DadosApi } from '../dados-api';

export const ROTULO_FONTE: Record<FonteDado, string> = {
  PUSH: 'Push pela API',
  BUNDLE: 'Dentro do bundle',
  HTTP_SEND: 'http.send sem cache',
  HTTP_SEND_CACHE: 'http.send com cache (30 s)',
};

/** Troca o departamento de um usuário no data.json do bundle (mantendo o resto do arquivo). */
export function trocarDepartamentoNoBundle(
  conteudo: string,
  usuario: string,
  departamento: string,
): string {
  const dados = JSON.parse(conteudo) as { departamentos?: Record<string, string> };
  dados.departamentos = { ...(dados.departamentos ?? {}), [usuario]: departamento };
  return JSON.stringify(dados, null, 2) + '\n';
}

@Component({
  selector: 'app-dados-page',
  imports: [PaginaCabecalho, TabelaEndpoints, VisorJson],
  templateUrl: './dados-page.html',
  host: { class: 'pagina', 'data-tipo': 'dados' },
})
export class DadosPage {
  private readonly api = inject(DadosApi);

  protected readonly dados = signal<DadosLab | null>(null);
  protected readonly comparacao = signal<ComparacaoFontes | null>(null);
  protected readonly usuario = signal('bruno');
  protected readonly departamento = signal('logistica');
  protected readonly ocupado = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);
  protected readonly rotuloFonte = ROTULO_FONTE;
  protected readonly formatarDuracao = formatarDuracao;

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'PUT /v1/data/lab/dados/departamentos',
      cli: 'curl -s -X PUT http://localhost:28181/v1/data/lab/dados/departamentos -d \'{"ana":"gerencia","bruno":"logistica"}\'',
      descricao: 'Push: grava o documento pela API. Vale na próxima decisão.',
    },
    {
      endpoint: 'GET /v1/data/lab',
      cli: 'curl -s http://localhost:28181/v1/data/lab?pretty=true',
      descricao:
        'Base documents (dados gravados) e virtual documents (regras avaliadas) no mesmo espaço.',
    },
    {
      endpoint: 'http.send({"url": …, "force_cache": true})',
      cli: 'curl -s http://localhost:28380/v1/dados/externos/departamentos',
      descricao:
        'O serviço de RH que a política consulta em tempo de decisão (demora 80 ms de propósito).',
    },
  ];

  constructor() {
    this.carregar();
  }

  protected carregar(): void {
    this.api.dados().subscribe({
      next: (r) => this.dados.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected async alterar(): Promise<void> {
    await this.executar(async () => {
      await firstValueFrom(this.api.alterar(this.usuario(), this.departamento().trim()));
      this.aviso.set('Gravado no OPA por push e no serviço de RH. Compare as fontes:');
      await this.comparar();
    });
  }

  protected async comparar(): Promise<void> {
    const r = await firstValueFrom(this.api.comparar(this.usuario()));
    this.comparacao.set(r.dados);
    this.carregar();
  }

  protected async compararAgora(): Promise<void> {
    await this.executar(() => this.comparar());
  }

  /** Muda o mesmo dado no data.json do bundle e publica: só chega ao OPA na próxima revisão ativada. */
  protected async mudarNoBundle(): Promise<void> {
    await this.executar(async () => {
      const estado = await firstValueFrom(this.api.bundle());
      const arquivo = estado.dados.arquivos.find((a) => a.caminho === 'lab/bundle/data.json');
      if (!arquivo)
        throw new Error('lab/bundle/data.json não está no espaço de trabalho do bundle');
      const novo = trocarDepartamentoNoBundle(
        arquivo.conteudo,
        this.usuario(),
        this.departamento().trim(),
      );
      await firstValueFrom(this.api.salvarArquivo(arquivo.caminho, novo));
      const pub = await firstValueFrom(this.api.publicar());
      this.aviso.set(
        `Publicada a revisão ${pub.dados.revisao}. O OPA busca em até 20 s: compare agora e de novo daqui a pouco.`,
      );
      await this.comparar();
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

  protected texto(evento: Event): string {
    return (evento.target as HTMLInputElement).value;
  }
}
