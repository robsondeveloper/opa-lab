/** Tipo visual de um módulo: corresponde à área de autorização que ele explora. */
export type TipoModulo =
  | 'sistema'
  | 'rego'
  | 'rbac'
  | 'jwt'
  | 'dados'
  | 'teste'
  | 'bundle'
  | 'decisao'
  | 'compile'
  | 'rebac'
  | 'api';

export type GrupoModulo = 'Fundamentos' | 'Rego na prática' | 'Operação' | 'ReBAC e ferramentas';

export interface ModuloLab {
  /** Rota do Angular ('' = início). */
  rota: string;
  titulo: string;
  tipo: TipoModulo;
  /** Caminho no OPA ou no OpenFGA que o módulo mais usa: aparece na navegação. */
  caminho: string;
  /** O que o aluno aprende ali, em uma frase. */
  aprende: string;
  grupo: GrupoModulo;
}

export const ROTULO_TIPO: Record<TipoModulo, string> = {
  sistema: 'SISTEMA',
  rego: 'REGO',
  rbac: 'RBAC/ABAC',
  jwt: 'JWT',
  dados: 'DADOS',
  teste: 'TESTE',
  bundle: 'BUNDLE',
  decisao: 'DECISÃO',
  compile: 'COMPILE',
  rebac: 'REBAC',
  api: 'API',
};

export const GRUPOS: readonly GrupoModulo[] = [
  'Fundamentos',
  'Rego na prática',
  'Operação',
  'ReBAC e ferramentas',
];

export const MODULOS: readonly ModuloLab[] = [
  {
    rota: '',
    titulo: 'Início e visão geral',
    tipo: 'sistema',
    caminho: '/health?bundles',
    aprende: 'Saúde do OPA, políticas carregadas, revisão do bundle ativo e o store do OpenFGA.',
    grupo: 'Fundamentos',
  },
  {
    rota: 'rego',
    titulo: 'Primeiros passos em Rego',
    tipo: 'rego',
    caminho: 'data.lab.rego',
    aprende: 'Política + input avaliados pela API e pelo opa eval: permitido, negado e indefinido.',
    grupo: 'Fundamentos',
  },
  {
    rota: 'api',
    titulo: 'Políticas de API (RBAC e ABAC)',
    tipo: 'rbac',
    caminho: 'data.lab.api.decisao',
    aprende:
      'Papel, dono do pedido, departamento e horário decidindo juntos, com os motivos da negação.',
    grupo: 'Rego na prática',
  },
  {
    rota: 'jwt',
    titulo: 'JWT e identidade',
    tipo: 'jwt',
    caminho: 'data.lab.jwt.decisao',
    aprende:
      'O OPA valida o token pela JWKS (http.send + decode_verify) e lê os papéis das claims.',
    grupo: 'Rego na prática',
  },
  {
    rota: 'dados',
    titulo: 'Dados externos',
    tipo: 'dados',
    caminho: 'data.lab.dados',
    aprende: 'Push pela API, dados no bundle e http.send: frescor × latência × disponibilidade.',
    grupo: 'Rego na prática',
  },
  {
    rota: 'testes',
    titulo: 'Testes de política',
    tipo: 'teste',
    caminho: 'opa test --coverage',
    aprende: 'Suíte *_test.rego com cobertura por linha, opa check --strict e opa fmt.',
    grupo: 'Operação',
  },
  {
    rota: 'bundles',
    titulo: 'Bundles e distribuição',
    tipo: 'bundle',
    caminho: '/v1/opa/bundles/lab.tar.gz',
    aprende:
      'Publicar uma revisão assinada e ver o OPA puxar, ativar ou recusar (e manter a anterior).',
    grupo: 'Operação',
  },
  {
    rota: 'decisoes',
    titulo: 'Decision logs e explicação',
    tipo: 'decisao',
    caminho: 'POST /v1/opa/logs',
    aprende: 'Cada decisão auditada com decision_id e revisão; mascaramento com system.log.mask.',
    grupo: 'Operação',
  },
  {
    rota: 'filtros',
    titulo: 'Filtros de dados (partial evaluation)',
    tipo: 'compile',
    caminho: 'POST /v1/compile',
    aprende: 'Da política a um WHERE: a Compile API devolve as condições que sobram para o banco.',
    grupo: 'Operação',
  },
  {
    rota: 'openfga',
    titulo: 'ReBAC com OpenFGA',
    tipo: 'rebac',
    caminho: '/stores/{id}/check',
    aprende: 'Pastas e documentos com owner, editor e viewer, herdados pela pasta pai.',
    grupo: 'ReBAC e ferramentas',
  },
  {
    rota: 'console',
    titulo: 'Console',
    tipo: 'api',
    caminho: '/v1/* · /stores/*',
    aprende: 'Chamada livre à API REST do OPA ou à API HTTP do OpenFGA, com o curl equivalente.',
    grupo: 'ReBAC e ferramentas',
  },
];
