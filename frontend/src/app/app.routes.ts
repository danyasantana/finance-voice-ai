import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    redirectTo: 'dashboard',
  },
  {
    path: 'dashboard',
    title: 'Dashboard · Finance Voice AI',
    loadComponent: () => import('./features/dashboard/dashboard').then((m) => m.Dashboard),
  },
  {
    path: 'assistant',
    title: 'Assistente · Finance Voice AI',
    loadComponent: () => import('./features/assistant/assistant').then((m) => m.Assistant),
  },
  {
    path: 'transactions',
    title: 'Transações · Finance Voice AI',
    loadComponent: () => import('./features/transactions/transactions').then((m) => m.Transactions),
  },
  {
    path: 'categories',
    title: 'Categorias · Finance Voice AI',
    loadComponent: () => import('./features/categories/categories').then((m) => m.Categories),
  },
  {
    path: 'reports',
    title: 'Relatórios · Finance Voice AI',
    loadComponent: () => import('./features/reports/reports').then((m) => m.Reports),
  },
  {
    path: 'settings',
    title: 'Configurações · Finance Voice AI',
    loadComponent: () => import('./features/settings/settings').then((m) => m.Settings),
  },
  {
    path: '**',
    redirectTo: 'dashboard',
  },
];
