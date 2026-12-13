import { expect, semViolacoes, test } from './apoio';

const ROTAS = ['/', '/rego', '/api', '/jwt', '/dados', '/testes', '/bundles', '/decisoes', '/filtros', '/openfga', '/console'];

test.describe('Acessibilidade no navegador (axe com contraste)', () => {
  for (const rota of ROTAS) {
    test(`${rota} sem violações`, async ({ page }) => {
      await page.goto(rota);
      await expect(page.locator('main h1')).toBeVisible();
      // espera os dados da tela (o terminal registra a primeira chamada)
      await expect(page.locator('app-terminal-dock .entrada').first()).toBeVisible();
      await semViolacoes(page);
    });
  }

  test('o terminal aberto e um resultado na tela não têm violações', async ({ page }) => {
    await page.goto('/api');
    await page.getByRole('button', { name: 'carla lê o pedido de outra pessoa' }).click();
    await expect(page.locator('main .veredito')).toHaveText(/negado/);
    await semViolacoes(page);
  });
});
