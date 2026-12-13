import { execFileSync } from 'node:child_process';
import { clicar, estadoInicial, expect, terminalComCli, test } from './apoio';

// Um teste por critério de aceite (labs-spec/02-opa-lab.md, seção 10, e os comuns que a interface alcança).

test.beforeEach(async ({ request }) => estadoInicial(request));

test('preparar é idempotente: na segunda vez, todos os passos dizem JA_EXISTIA', async ({ page, request }) => {
  await request.post('/v1/sistema/preparar');
  const segunda = await (await request.post('/v1/sistema/preparar')).json();
  const situacoes = new Set(segunda.dados.passos.map((p: { situacao: string }) => p.situacao));
  expect([...situacoes]).toEqual(['JA_EXISTIA']);

  await page.goto('/');
  await clicar(page, 'Preparar');
  await expect(page.locator('main')).toContainText('0 criados, 0 atualizados');
  await terminalComCli(page);
});

test('Rego: API e opa eval concordam, nos três estados', async ({ page }) => {
  await page.goto('/rego');
  const politica = page.getByLabel('Política (módulo lab-rego)');
  const input = page.getByLabel('Input (JSON)');
  await expect(politica).toHaveValue(/package lab\.rego/);
  await clicar(page, 'Restaurar a política');
  await expect(politica).toHaveValue(/default allow := false/);

  await clicar(page, 'Avaliar');
  const resultado = page.locator('main .resultado');
  await expect(resultado).toContainText('API REST: permitido');
  await expect(resultado).toContainText('opa eval: permitido');
  await expect(resultado).toContainText('os dois caminhos concordam');
  await terminalComCli(page);

  await input.fill(JSON.stringify({ usuario: { nome: 'carla', papel: 'cliente' }, acao: 'ler' }));
  await clicar(page, 'Avaliar');
  await expect(resultado).toContainText('API REST: negado');
  await expect(resultado).toContainText('opa eval: negado');

  await politica.fill((await politica.inputValue()).replace('default allow := false', ''));
  await clicar(page, 'Avaliar');
  await expect(resultado).toContainText('API REST: indefinido');
  await expect(resultado).toContainText('opa eval: indefinido');
  await expect(resultado).toContainText('os dois caminhos concordam');

  // erro de sintaxe com linha e coluna
  await politica.fill('package lab.rego\nallow if {');
  await clicar(page, 'Avaliar');
  await expect(page.locator('main .erro-msg')).toContainText(/linha|:\d+:\d+|line/);
});

test('JWT do mini-emissor validado pela JWKS; expirado e aud errado negados com motivo', async ({ page }) => {
  await page.goto('/jwt');
  const decisao = page.locator('main .resultado').last();

  await clicar(page, 'Emitir');
  await clicar(page, 'Avaliar');
  await expect(decisao.locator('.veredito')).toHaveText('permitido');
  await expect(decisao).toContainText('token válido');
  await expect(decisao).toContainText('vendedor');
  await terminalComCli(page);

  await page.getByLabel('Audiência (aud)').fill('outra-api');
  await clicar(page, 'Emitir');
  await clicar(page, 'Avaliar');
  await expect(decisao.locator('.veredito')).toHaveText('negado');
  await expect(decisao.locator('.motivos')).toContainText('aud:');

  await page.getByLabel('Audiência (aud)').fill('lab-api');
  await page.getByLabel('Validade (s)').fill('1');
  await clicar(page, 'Emitir');
  await page.waitForTimeout(2_500);
  await clicar(page, 'Avaliar');
  await expect(decisao.locator('.veredito')).toHaveText('negado');
  await expect(decisao.locator('.motivos')).toContainText('expirado');

  await clicar(page, 'Adulterar a assinatura');
  await clicar(page, 'Avaliar');
  await expect(decisao.locator('.motivos')).toContainText('assinatura');
});

test('bundle: revisão nova ativa sozinha (visível em /v1/status) e revisão inválida não derruba a ativa', async ({
  page,
  request,
}) => {
  test.setTimeout(180_000);
  await page.goto('/bundles');
  await page.getByRole('combobox', { name: 'Arquivo' }).selectOption('lab/bundle/data.json');
  const conteudo = page.getByLabel(/Conteúdo de/);
  await conteudo.fill((await conteudo.inputValue()).replace('"desconto_vip": 10', '"desconto_vip": 15'));
  await clicar(page, 'Publicar');
  const publicada = (await page.locator('.metricas dd').first().textContent())?.trim();
  expect(publicada).toMatch(/^r\d+/);
  await expect(page.getByText('o OPA está com a revisão publicada')).toBeVisible({ timeout: 60_000 });
  const status = await (await request.get('http://localhost:28181/v1/status')).json();
  expect(status.result.bundles.lab.active_revision).toBe(publicada);
  await terminalComCli(page);

  // erro de sintaxe: o opa build recusa; publicando sem compilar, o OPA recusa e mantém a revisão
  await page.getByRole('combobox', { name: 'Arquivo' }).selectOption('lab/bundle/loja.rego');
  await conteudo.fill((await conteudo.inputValue()) + '\nquebrada if {\n');
  await clicar(page, 'Publicar');
  await expect(page.locator('main .erro-msg')).toBeVisible();
  await clicar(page, 'Publicar sem compilar');
  await expect(page.getByText('O OPA recusou a última revisão que baixou')).toBeVisible({ timeout: 60_000 });
  await expect(page.locator('.metricas dd').nth(1)).toHaveText(publicada ?? '');
  const depois = await (await request.get('http://localhost:28181/v1/status')).json();
  expect(depois.result.bundles.lab.active_revision).toBe(publicada);

  // volta ao original
  await clicar(page, 'Restaurar os arquivos');
  await clicar(page, 'Publicar');
  await expect(page.getByText('o OPA está com a revisão publicada')).toBeVisible({ timeout: 60_000 });
});

test('decision logs chegam ao backend, com a máscara apagando senha e cartão', async ({ page, request }) => {
  const total = async () => (await (await request.get('/v1/decisoes')).json()).dados.total as number;
  await page.goto('/decisoes');
  await clicar(page, 'Ligar a máscara');
  await expect(page.locator('main')).toContainText('Máscara ligada');
  const antes = await total();
  await clicar(page, 'Fazer três decisões');
  // o OPA envia em lote, a cada 5 a 10 s
  await expect.poll(total, { timeout: 30_000 }).toBeGreaterThanOrEqual(antes + 3);

  // a mais recente primeiro (chega pelo SSE)
  const linha = page.locator('main tbody tr').first();
  await expect(linha).toContainText('senha', { timeout: 10_000 });
  await expect(linha).toContainText('cartao');
  await expect(linha).toContainText(/r\d+/);
  await linha.getByRole('button', { name: 'Ver' }).click();
  const entrada = page.locator('main .resultado pre').first();
  await expect(entrada).not.toContainText('s3cr3ta');
  await expect(entrada).not.toContainText('4111111111111111');
  await terminalComCli(page);

  await clicar(page, 'Negação com trace');
  await expect(page.locator('main .trace').last()).toContainText('Enter');
  await clicar(page, 'Desligar a máscara');
});

test('Compile API: WHERE legível e filtro conferindo com as decisões individuais', async ({ page }) => {
  await page.goto('/filtros');
  await expect(page.getByLabel(/Política lab-filtros/)).toHaveValue(/package lab\.filtros/);
  await clicar(page, 'Restaurar a política');
  await clicar(page, 'Compilar');
  const resultado = page.locator('main .resultado');
  await expect(resultado).toContainText("departamento = 'vendas'");
  await expect(resultado).toContainText('o filtro concorda com a avaliação pedido a pedido');
  await expect(resultado).toContainText('WHERE');
  await terminalComCli(page);

  await page.getByRole('combobox', { name: 'Usuário' }).selectOption('ana');
  await clicar(page, 'Compilar');
  await expect(resultado).toContainText('Filtro de ana');
  await expect(resultado).toContainText('o filtro concorda');

  await page.getByRole('combobox', { name: 'Usuário' }).selectOption('bruno');
  await clicar(page, 'Adicionar regra do suporte');
  await clicar(page, 'Compilar');
  await expect(resultado).toContainText('OR');
  await expect(resultado).toContainText('suporte');
  await expect(resultado).toContainText('o filtro concorda');
});

test('OpenFGA: check, list-objects e expand com herança por pasta; restart + preparar recupera o store', async ({
  page,
}) => {
  test.setTimeout(150_000);
  await page.goto('/openfga');
  const veredito = page.locator('main .resultado .veredito');
  await clicar(page, 'check');
  await expect(veredito).toHaveText('allowed: false');

  await clicar(page, 'Dar viewer a carla em folder:financeiro');
  await expect(page.locator('main .lab tbody')).toContainText('folder:financeiro');
  await clicar(page, 'check');
  await expect(veredito).toHaveText('allowed: true');
  await terminalComCli(page);

  await clicar(page, 'list-objects');
  await expect(page.locator('main .resultado .chips')).toContainText('document:balanco');
  await clicar(page, 'list-users');
  await expect(page.locator('main .resultado .chips')).toContainText('user:carla');
  await clicar(page, 'expand');
  await expect(page.locator('main .resultado pre')).toContainText('folder:financeiro');

  await page.getByRole('button', { name: 'Remover a tupla user:carla viewer folder:financeiro' }).click();
  await clicar(page, 'check');
  await expect(veredito).toHaveText('allowed: false');

  // OpenFGA em memória: reiniciar apaga o store; preparar recria
  execFileSync('docker', ['compose', 'restart', 'openfga'], { cwd: '..', stdio: 'ignore' });
  await page.goto('/');
  await expect(page.locator('app-navegacao app-status-servidor')).toContainText('degradado', { timeout: 60_000 });
  await clicar(page, 'Preparar');
  await expect(page.locator('app-navegacao app-status-servidor')).toContainText('ativo', { timeout: 60_000 });
  await page.goto('/openfga');
  await expect(page.locator('main .lab tbody')).toContainText('document:catalogo');
});
