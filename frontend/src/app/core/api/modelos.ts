// Tipos do contrato da API do lab: espelho do docs/API.md (e dos DTOs do backend).
// O teste de acessibilidade usa respostas gravadas do backend real tipadas com estes tipos,
// o que também segura o contrato.

/** JSON arbitrário (input, resultado de uma regra, resposta crua do OPA ou do OpenFGA). */
export type Json = unknown;

// ---------------------------------------------------------------------------------------------
// Envelope didático
// ---------------------------------------------------------------------------------------------

export type AlvoChamada = 'OPA' | 'OPENFGA' | 'PROCESSO' | 'EMISSOR' | 'EVENTO';

export interface Chamada {
  alvo: AlvoChamada;
  cli: string | null;
  metodo: string;
  caminho: string;
  status: number | null;
  duracaoMs: number;
  identidade: string | null;
  cabecalhos: string[];
  corpo: string | null;
  resposta: string | null;
  erro: string | null;
}

export interface Resultado<T> {
  dados: T;
  chamadas: Chamada[];
  duracaoMs: number;
}

export interface Erro {
  status: number;
  mensagem: string;
  chamadas: Chamada[];
}

// ---------------------------------------------------------------------------------------------
// Sistema
// ---------------------------------------------------------------------------------------------

export type EstadoSaude = 'ATIVO' | 'DEGRADADO' | 'INDISPONIVEL';
export type SituacaoPasso = 'CRIADO' | 'JA_EXISTIA' | 'ATUALIZADO';

export interface Saude {
  estado: EstadoSaude;
  versao: string | null;
  latenciaMs: number;
  detalhe: string;
}

export interface ErroBundle {
  codigo: string | null;
  mensagem: string;
}

export interface BundleResumo {
  revisaoAtiva: string | null;
  revisaoPublicada: string | null;
  ultimaAtivacao: string | null;
  erros: ErroBundle[];
}

export interface PoliticaResumo {
  id: string;
  linhas: number;
}

export interface OpaStatus {
  versao: string | null;
  saudavel: boolean;
  bundle: BundleResumo;
  politicas: PoliticaResumo[];
  config: Json;
}

export interface OpenFgaResumo {
  disponivel: boolean;
  storeId: string | null;
  modeloId: string | null;
  tuplas: number;
}

export interface EmissorResumo {
  kidAtual: string;
  chaves: number;
  issuer: string;
}

export interface Status {
  opa: OpaStatus;
  openfga: OpenFgaResumo;
  emissor: EmissorResumo;
  decisoesRecebidas: number;
}

export interface PassoPreparacao {
  descricao: string;
  situacao: SituacaoPasso;
}

export interface Preparacao {
  passos: PassoPreparacao[];
}

export interface Endereco {
  nome: string;
  url: string;
}

export interface Persona {
  usuario: string;
  papeis: string[];
  departamento: string | null;
  descricao: string;
}

export interface Credenciais {
  enderecos: Endereco[];
  personas: Persona[];
  comandos: string[];
}

// ---------------------------------------------------------------------------------------------
// Emissor de JWT
// ---------------------------------------------------------------------------------------------

export interface ChaveEmissor {
  kid: string;
  criadaEm: string;
  atual: boolean;
}

export interface ChavesEmissor {
  issuer: string;
  jwksUrlInterna: string;
  kidAtual: string;
  chaves: ChaveEmissor[];
}

export interface EmitirToken {
  usuario: string;
  papeis: string[];
  departamento?: string | null;
  aud?: string | null;
  ttlSegundos?: number;
}

export interface TokenEmitido {
  token: string;
  kid: string;
  expiraEm: string;
  cabecalho: Record<string, Json>;
  payload: Record<string, Json>;
}

// ---------------------------------------------------------------------------------------------
// OPA → backend (decision logs, status, eventos SSE)
// ---------------------------------------------------------------------------------------------

export interface StatusBundle {
  revisaoAtiva: string | null;
  ultimaRequisicao: string | null;
  ultimoDownload: string | null;
  ultimaAtivacao: string | null;
  erros: ErroBundle[];
  versaoOpa: string | null;
}

export interface DecisaoRecebida {
  decisionId: string;
  quando: string;
  caminho: string | null;
  revisoes: Record<string, string>;
  input: Json;
  resultado: Json;
  removidos: string[];
  metricas: Record<string, number> | null;
  requisitadoPor: string | null;
}

export type TipoEventoOpa = 'DECISOES' | 'STATUS' | 'BUNDLE' | 'PING';

export interface EventoOpa {
  tipo: TipoEventoOpa;
  quando: string;
  resumo: string;
  decisoes: DecisaoRecebida[] | null;
  status: StatusBundle | null;
  statusHttp: number | null;
  chamada: Chamada | null;
}

// ---------------------------------------------------------------------------------------------
// Rego (módulo 2)
// ---------------------------------------------------------------------------------------------

export type EstadoAvaliacao = 'PERMITIDO' | 'NEGADO' | 'INDEFINIDO' | 'VALOR';

export interface PoliticaRego {
  politica: string;
  original: string;
  input: Json;
  regra: string;
}

export interface AvaliarRego {
  politica: string;
  input: Json;
  regra: string;
}

export interface ResultadoCli {
  estado: EstadoAvaliacao | null;
  resultado: Json;
  disponivel: boolean;
}

export interface AvaliacaoRego {
  estado: EstadoAvaliacao;
  resultado: Json;
  explicacao: string[];
  metricas: Record<string, number> | null;
  cli: ResultadoCli;
  iguais: boolean;
}

// ---------------------------------------------------------------------------------------------
// Políticas de API (módulo 3)
// ---------------------------------------------------------------------------------------------

export interface Pedido {
  id: string;
  dono: string;
  departamento: string;
  valor: number;
  status: string;
}

export interface CenarioApi {
  personas: Persona[];
  pedidos: Pedido[];
  departamentos: Record<string, string>;
  horario: { inicio: number; fim: number };
}

export interface DecidirApi {
  usuario: string;
  metodo: string;
  caminho: string;
  hora: number;
  senha?: string | null;
  cartao?: string | null;
  explicar?: boolean;
  proveniencia?: boolean;
}

export interface DecisaoApi {
  allow: boolean;
  motivos: string[];
  input: Json;
  decisionId: string | null;
  explicacao: string[] | null;
  proveniencia: ({ bundles?: Record<string, { revision: string }> } & Record<string, Json>) | null;
  metricas: Record<string, number> | null;
}

// ---------------------------------------------------------------------------------------------
// JWT (módulo 4)
// ---------------------------------------------------------------------------------------------

export interface AvaliarJwt {
  token: string;
  metodo?: string;
  caminho?: string;
}

export interface DecisaoJwt {
  allow: boolean;
  motivos: string[];
  valido: boolean;
  usuario: string | null;
  papeis: string[];
  kid: string | null;
  jwksUrl: string;
}

// ---------------------------------------------------------------------------------------------
// Dados externos (módulo 5)
// ---------------------------------------------------------------------------------------------

export type FonteDado = 'PUSH' | 'BUNDLE' | 'HTTP_SEND' | 'HTTP_SEND_CACHE';

export interface DadosLab {
  base: Json;
  bundle: Json;
  virtual: Json;
  revisaoBundle: string | null;
}

export interface Departamentos {
  departamentos: Record<string, string>;
}

export interface Fonte {
  fonte: FonteDado;
  regra: string;
  valor: string | null;
  avaliacaoMs: number | null;
  descricao: string;
}

export interface ComparacaoFontes {
  usuario: string;
  fontes: Fonte[];
}

// ---------------------------------------------------------------------------------------------
// Bundle (módulo 7)
// ---------------------------------------------------------------------------------------------

export type ModoPublicacao = 'NORMAL' | 'SEM_COMPILAR' | 'ADULTERADO';

export interface ArquivoBundle {
  caminho: string;
  conteudo: string;
  modificado: boolean;
}

export interface Publicacao {
  revisao: string;
  modo: ModoPublicacao;
  quando: string;
  tamanhoBytes: number;
  assinado: boolean;
  arquivos: string[];
  mensagem: string;
}

export interface EstadoBundle {
  arquivos: ArquivoBundle[];
  manifesto: { revision: string; roots: string[] } | null;
  revisaoPublicada: string | null;
  revisaoAtiva: string | null;
  publicacoes: Publicacao[];
  status: StatusBundle | null;
  consultasDoOpa: number;
}

export interface AvaliacaoBundle {
  resultado: Json;
  revisao: string | null;
}

// ---------------------------------------------------------------------------------------------
// Testes de política (módulo 6)
// ---------------------------------------------------------------------------------------------

export interface Teste {
  pacote: string;
  nome: string;
  ok: boolean;
  duracaoMs: number;
  falha: string | null;
}

export interface CoberturaArquivo {
  arquivo: string;
  percentual: number | null;
  naoCobertas: number[];
}

export interface Cobertura {
  percentual: number | null;
  arquivos: CoberturaArquivo[];
}

export interface ResultadoTestes {
  passou: boolean;
  total: number;
  falhas: number;
  testes: Teste[];
  cobertura: Cobertura;
}

export interface SaidaProcesso {
  ok: boolean;
  codigoSaida: number;
  saida: string | null;
}

export type TipoLinhaDiff = '+' | '-' | ' ' | '…';

export interface LinhaDiff {
  tipo: TipoLinhaDiff;
  numero: number | null;
  texto: string;
}

export interface ArquivoFormatado {
  arquivo: string;
  diff: LinhaDiff[];
}

export interface Formatacao {
  ok: boolean;
  arquivos: ArquivoFormatado[];
  erro: string | null;
}

// ---------------------------------------------------------------------------------------------
// Decision logs (módulo 8)
// ---------------------------------------------------------------------------------------------

export interface Decisoes {
  mascaramentoAtivo: boolean;
  total: number;
  decisoes: DecisaoRecebida[];
}

export interface Mascaramento {
  ativo: boolean;
}

// ---------------------------------------------------------------------------------------------
// Filtros (módulo 9)
// ---------------------------------------------------------------------------------------------

export interface PoliticaFiltros {
  politica: string;
  original: string;
}

export interface CompilarFiltro {
  usuario: string;
  politica?: string | null;
}

export interface PedidoFiltrado extends Pedido {
  peloFiltro: boolean | null;
  individual: boolean;
}

export interface Filtro {
  usuario: string;
  consultas: string[][];
  where: string | null;
  sqlNativo: string;
  aviso: string | null;
  residual: Json;
  pedidos: PedidoFiltrado[];
  confere: boolean | null;
}

// ---------------------------------------------------------------------------------------------
// OpenFGA (módulo 10)
// ---------------------------------------------------------------------------------------------

export interface Tupla {
  user: string;
  relation: string;
  object: string;
}

export interface EstadoOpenFga {
  storeId: string;
  modeloId: string;
  dsl: string;
  tuplas: Tupla[];
}

export interface CheckFga {
  permitido: boolean;
}

export interface ListarObjetos {
  user: string;
  relation: string;
  type: string;
}

export interface ListarUsuarios {
  object: string;
  relation: string;
  userType: string;
}

export interface ListaFga {
  itens: string[];
}

export interface Expandir {
  relation: string;
  object: string;
}

export interface ExpansaoFga {
  arvore: Json;
  linhas: string[];
}

// ---------------------------------------------------------------------------------------------
// Console (módulo 11)
// ---------------------------------------------------------------------------------------------

export type AlvoConsole = 'OPA' | 'OPENFGA';

export interface ConsoleRequest {
  alvo: AlvoConsole;
  metodo: string;
  caminho: string;
  corpo?: string | null;
}

export interface Console {
  status: number;
  resposta: Json;
  erro: string | null;
}
