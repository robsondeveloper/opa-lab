import { Component, computed, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import {
  ArquivoBundle,
  Formatacao,
  ResultadoTestes,
  SaidaProcesso,
} from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarDuracao } from '../../../core/util/formatos';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { TestesApi } from '../testes-api';

export interface LinhaCodigo {
  numero: number;
  texto: string;
  naoCoberta: boolean;
}

/** Numera o arquivo e marca as linhas que nenhum teste executou. */
export function linhasComCobertura(
  conteudo: string,
  naoCobertas: readonly number[],
): LinhaCodigo[] {
  const faltam = new Set(naoCobertas);
  return conteudo
    .replace(/\n$/, '')
    .split('\n')
    .map((texto, i) => ({ numero: i + 1, texto, naoCoberta: faltam.has(i + 1) }));
}

const LOJA = 'lab/bundle/loja.rego';
const LOJA_TESTE = 'lab/bundle/loja_test.rego';

@Component({
  selector: 'app-testes-page',
  imports: [PaginaCabecalho, TabelaEndpoints],
  templateUrl: './testes-page.html',
  host: { class: 'pagina', 'data-tipo': 'teste' },
})
export class TestesPage {
  private readonly api = inject(TestesApi);

  protected readonly arquivos = signal<ArquivoBundle[]>([]);
  protected readonly testes = signal<ResultadoTestes | null>(null);
  protected readonly check = signal<SaidaProcesso | null>(null);
  protected readonly fmt = signal<Formatacao | null>(null);
  protected readonly arquivoCobertura = signal(LOJA);
  protected readonly ocupado = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);
  protected readonly formatarDuracao = formatarDuracao;

  protected readonly codigo = computed(() => {
    const caminho = this.arquivoCobertura();
    const arquivo = this.arquivos().find((a) => a.caminho === caminho);
    const cobertura = this.testes()?.cobertura.arquivos.find((c) => c.arquivo === caminho);
    return arquivo ? linhasComCobertura(arquivo.conteudo, cobertura?.naoCobertas ?? []) : [];
  });

  protected readonly modificados = computed(() =>
    this.arquivos()
      .filter((a) => a.modificado)
      .map((a) => a.caminho),
  );

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'opa test --coverage',
      cli: 'docker run --rm -v "$PWD/bundle:/w/bundle" -w /w openpolicyagent/opa:1.23.2 test -v --coverage bundle',
      descricao:
        'Roda toda regra test_* dos *_test.rego. --coverage diz quais linhas foram executadas.',
    },
    {
      endpoint: 'opa check --strict',
      cli: 'docker run --rm -v "$PWD/bundle:/w/bundle" -w /w openpolicyagent/opa:1.23.2 check --strict bundle',
      descricao:
        'Compila sem avaliar; o modo estrito recusa variáveis não usadas, imports duplicados e afins.',
    },
    {
      endpoint: 'opa fmt',
      cli: 'docker run --rm -v "$PWD/bundle:/w/bundle" -w /w openpolicyagent/opa:1.23.2 fmt --diff bundle',
      descricao: 'Formatação canônica (como gofmt). --list mostra quem mudaria; -w grava.',
    },
  ];

  constructor() {
    this.carregar();
  }

  private carregar(): void {
    this.api.bundle().subscribe({
      next: (r) => this.arquivos.set(r.dados.arquivos),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected rodarTestes(): Promise<void> {
    return this.executar(async () =>
      this.testes.set((await firstValueFrom(this.api.executar())).dados),
    );
  }

  protected rodarCheck(): Promise<void> {
    return this.executar(async () =>
      this.check.set((await firstValueFrom(this.api.check())).dados),
    );
  }

  protected rodarFmt(): Promise<void> {
    return this.executar(async () => this.fmt.set((await firstValueFrom(this.api.fmt())).dados));
  }

  /** Roteiro 2: muda o desconto VIP esperado num teste, que passa a falhar. */
  protected quebrarTeste(): Promise<void> {
    return this.editar(
      LOJA_TESTE,
      (c) => c.replace('desconto == 10', 'desconto == 99'),
      'O teste test_desconto_vip agora espera 99 de desconto. Rode os testes.',
    );
  }

  /** Roteiro 3: espaços a mais numa regra, que o fmt vai apontar. */
  protected desformatar(): Promise<void> {
    return this.editar(
      LOJA,
      (c) =>
        c.replace('frete_gratis if input.cliente.vip', 'frete_gratis   if    input.cliente.vip'),
      'loja.rego ganhou espaços a mais. Rode o fmt.',
    );
  }

  protected restaurar(): Promise<void> {
    return this.executar(async () => {
      this.arquivos.set((await firstValueFrom(this.api.restaurar())).dados.arquivos);
      this.aviso.set('Espaço de trabalho do bundle restaurado aos arquivos originais.');
    });
  }

  private editar(
    caminho: string,
    trocar: (conteudo: string) => string,
    mensagem: string,
  ): Promise<void> {
    return this.executar(async () => {
      const arquivo = this.arquivos().find((a) => a.caminho === caminho);
      if (!arquivo) throw new Error(`${caminho} não está no espaço de trabalho`);
      const novo = trocar(arquivo.conteudo);
      if (novo === arquivo.conteudo)
        throw new Error('O trecho esperado não está mais no arquivo: use Restaurar.');
      await firstValueFrom(this.api.salvar(caminho, novo));
      this.carregar();
      this.aviso.set(mensagem);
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
    return (evento.target as HTMLSelectElement).value;
  }
}
