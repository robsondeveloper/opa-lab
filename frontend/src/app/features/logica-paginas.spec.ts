import { DecisaoRecebida } from '../core/api/modelos';
import { lerInput } from '../core/util/entrada-json';
import { corpoInvalido } from './console/console-page/console-page';
import { trocarDepartamentoNoBundle } from './dados/dados-page/dados-page';
import { juntarDecisoes, resumoResultado } from './decisoes/decisoes-page/decisoes-page';
import { partesJwt } from './jwt/jwt-page/jwt-page';
import { mesmaTupla } from './openfga/openfga-page/openfga-page';
import { linhasComCobertura } from './testes/testes-page/testes-page';

function decisao(id: string, quando: string): DecisaoRecebida {
  return {
    decisionId: id,
    quando,
    caminho: 'lab/api/decisao',
    input: {},
    resultado: true,
    revisoes: {},
    removidos: [],
    requisitadoPor: null,
    metricas: {},
  };
}

describe('lógica das telas', () => {
  it('lerInput aceita só objetos JSON e explica o erro', () => {
    expect(lerInput('{"a": 1}')).toEqual({ valor: { a: 1 } });
    expect(lerInput('[1]')).toHaveProperty('erro');
    expect(lerInput('null')).toHaveProperty('erro');
    expect('erro' in lerInput('{a')).toBe(true);
  });

  it('partesJwt separa as três partes e recusa o que não é JWT', () => {
    expect(partesJwt(' a.b.c ')).toEqual({ cabecalho: 'a', payload: 'b', assinatura: 'c' });
    expect(partesJwt('a.b')).toBeNull();
  });

  it('trocarDepartamentoNoBundle muda só o departamento e preserva o resto', () => {
    const original = JSON.stringify({
      departamentos: { ana: 'gerencia', bruno: 'vendas' },
      loja: { vip: 10 },
    });
    const novo = JSON.parse(trocarDepartamentoNoBundle(original, 'bruno', 'logistica'));
    expect(novo).toEqual({
      departamentos: { ana: 'gerencia', bruno: 'logistica' },
      loja: { vip: 10 },
    });
  });

  it('linhasComCobertura numera a partir de 1 e marca as não cobertas', () => {
    const linhas = linhasComCobertura('a\nb\nc\n', [2]);
    expect(linhas).toHaveLength(3);
    expect(linhas.map((l) => l.naoCoberta)).toEqual([false, true, false]);
    expect(linhas[2]).toEqual({ numero: 3, texto: 'c', naoCoberta: false });
  });

  it('juntarDecisoes remove repetidas e ordena das mais recentes', () => {
    const aoVivo = [decisao('b', '2026-12-12T10:00:02Z')];
    const lidas = [
      decisao('a', '2026-12-12T10:00:01Z'),
      decisao('b', '2026-12-12T10:00:02Z'),
      decisao('c', '2026-12-12T10:00:03Z'),
    ];
    expect(juntarDecisoes(aoVivo, lidas).map((d) => d.decisionId)).toEqual(['c', 'b', 'a']);
  });

  it('resumoResultado explica allow e motivos, e trata indefinido', () => {
    expect(resumoResultado({ allow: true, motivos: [] })).toBe('permitido');
    expect(resumoResultado({ allow: false, motivos: ['dono', 'horário'] })).toBe(
      'negado: dono; horário',
    );
    expect(resumoResultado(undefined)).toBe('indefinido');
    expect(resumoResultado('x'.repeat(100)).endsWith('…')).toBe(true);
  });

  it('corpoInvalido exige JSON, exceto no PUT de política', () => {
    expect(
      corpoInvalido({ alvo: 'OPA', metodo: 'POST', caminho: '/v1/query', corpo: '{"query":"1"}' }),
    ).toBeNull();
    expect(
      corpoInvalido({ alvo: 'OPA', metodo: 'POST', caminho: '/v1/query', corpo: '{' }),
    ).toContain('JSON');
    expect(
      corpoInvalido({
        alvo: 'OPA',
        metodo: 'PUT',
        caminho: '/v1/policies/teste-x',
        corpo: 'package teste',
      }),
    ).toBeNull();
    expect(
      corpoInvalido({ alvo: 'OPENFGA', metodo: 'GET', caminho: '/stores', corpo: null }),
    ).toBeNull();
  });

  it('mesmaTupla compara os três campos', () => {
    const t = { user: 'user:carla', relation: 'viewer', object: 'folder:financeiro' };
    expect(mesmaTupla(t, { ...t })).toBe(true);
    expect(mesmaTupla(t, { ...t, relation: 'editor' })).toBe(false);
  });
});
