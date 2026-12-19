import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/auth/auth.guard';

const placeholder = (path: string, title: string) => ({
  path,
  title: `${title} · Mythic Chipworks`,
  data: { title },
  loadComponent: () => import('./features/placeholder/placeholder').then((m) => m.Placeholder),
});

export const routes: Routes = [
  {
    path: 'login',
    title: 'Sign in · Mythic Chipworks',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/login/login').then((m) => m.Login),
  },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./layout/shell').then((m) => m.Shell),
    children: [
      {
        path: '',
        title: 'Overview · Mythic Chipworks',
        loadComponent: () => import('./features/home/home').then((m) => m.Home),
      },
      placeholder('products', 'Products'),
      placeholder('customers', 'Customers'),
      placeholder('suppliers', 'Suppliers'),
      placeholder('invoices', 'Sales invoices'),
      placeholder('deliveries', 'Supplier deliveries'),
      placeholder('stock-movements', 'Stock movements'),
    ],
  },
  { path: '**', redirectTo: '' },
];
