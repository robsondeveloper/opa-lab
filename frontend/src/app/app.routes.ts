import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    title: 'OPA Lab',
    loadComponent: () =>
      import('./features/inicio/inicio-page/inicio-page').then((m) => m.InicioPage),
  },
  {
    path: 'rego',
    title: 'Primeiros passos em Rego · OPA Lab',
    loadComponent: () => import('./features/rego/rego-page/rego-page').then((m) => m.RegoPage),
  },
  {
    path: 'api',
    title: 'Políticas de API · OPA Lab',
    loadComponent: () => import('./features/api/api-page/api-page').then((m) => m.ApiPage),
  },
  {
    path: 'jwt',
    title: 'JWT e identidade · OPA Lab',
    loadComponent: () => import('./features/jwt/jwt-page/jwt-page').then((m) => m.JwtPage),
  },
  {
    path: 'dados',
    title: 'Dados externos · OPA Lab',
    loadComponent: () => import('./features/dados/dados-page/dados-page').then((m) => m.DadosPage),
  },
  {
    path: 'testes',
    title: 'Testes de política · OPA Lab',
    loadComponent: () =>
      import('./features/testes/testes-page/testes-page').then((m) => m.TestesPage),
  },
  {
    path: 'bundles',
    title: 'Bundles e distribuição · OPA Lab',
    loadComponent: () =>
      import('./features/bundles/bundles-page/bundles-page').then((m) => m.BundlesPage),
  },
  {
    path: 'decisoes',
    title: 'Decision logs · OPA Lab',
    loadComponent: () =>
      import('./features/decisoes/decisoes-page/decisoes-page').then((m) => m.DecisoesPage),
  },
  {
    path: 'filtros',
    title: 'Filtros de dados · OPA Lab',
    loadComponent: () =>
      import('./features/filtros/filtros-page/filtros-page').then((m) => m.FiltrosPage),
  },
  {
    path: 'openfga',
    title: 'ReBAC com OpenFGA · OPA Lab',
    loadComponent: () =>
      import('./features/openfga/openfga-page/openfga-page').then((m) => m.OpenFgaPage),
  },
  {
    path: 'console',
    title: 'Console · OPA Lab',
    loadComponent: () =>
      import('./features/console/console-page/console-page').then((m) => m.ConsolePage),
  },
  { path: '**', redirectTo: '' },
];
