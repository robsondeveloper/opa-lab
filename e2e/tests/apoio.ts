import AxeBuilder from '@axe-core/playwright';
import { expect, test as base, type APIRequestContext, type Page } from '@playwright/test';

/** Todo teste falha se a página registrar erro no console do navegador. */
export const test = base.extend<{ errosConsole: string[] }>({
  errosConsole: [
    async ({ page }, use) => {
      const erros: string[] = [];
      page.on('pageerror', (e) => erros.push(e.message));
      page.on('console', (m) => {
        // Respostas 4xx/5xx que a própria tela explica (ex.: bundle recusado) também viram "error" no console
        // do Chromium; só contam os erros de script.
        if (m.type() === 'error' && !m.text().startsWith('Failed to load resource')) erros.push(m.text());
      });
      await use(erros);
      expect(erros, 'erros no console do navegador').toEqual([]);
    },
    { auto: true },
  ],
});
export { expect };

/** Clica num botão de <main> pelo nome acessível exato. */
export async function clicar(page: Page, nome: string): Promise<void> {
  await page.locator('main').getByRole('button', { name: nome, exact: true }).click();
}

/**
 * Volta o lab ao estado que os testes esperam: arquivos originais do bundle, máscara desligada, bruno em vendas
 * e sem a tupla do roteiro do OpenFGA. (As políticas lab-rego e lab-filtros, cada teste restaura pela tela.)
 */
export async function estadoInicial(request: APIRequestContext): Promise<void> {
  // idempotente; recria o store do OpenFGA se um teste anterior o reiniciou
  await request.post('/v1/sistema/preparar');
  await request.post('/v1/bundle/restaurar');
  // 400 quando a tupla não existe: tudo bem
  await request.post('/v1/openfga/tuplas/remover', {
    data: { user: 'user:carla', relation: 'viewer', object: 'folder:financeiro' },
  });
  await request.put('/v1/decisoes/mascaramento', { data: { ativo: false } });
  await request.put('/v1/dados/departamentos/bruno', { data: { departamento: 'vendas' } });
}

/** A última entrada do terminal tem ao menos uma linha de CLI equivalente (curl, opa, fga ou docker). */
export async function terminalComCli(page: Page): Promise<void> {
  const cli = page.locator('app-terminal-dock .cmd__texto').first();
  await expect(cli).toBeVisible();
  await expect(cli).toHaveText(/(curl|opa|fga|docker|mkdir) /);
}

/** axe-core no navegador de verdade (com contraste de cores): WCAG 2.0, 2.1 e 2.2 A/AA e boas práticas. */
export async function semViolacoes(page: Page): Promise<void> {
  const resultado = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa', 'best-practice'])
    .analyze();
  const violacoes = resultado.violations.map(
    (v) => `${v.id} (${v.impact}) x${v.nodes.length}: ${v.nodes.slice(0, 3).map((n) => n.target.join(' ')).join(' | ')}`,
  );
  expect(violacoes, `violações do axe em ${page.url()}`).toEqual([]);
}
