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
      {
        path: 'products',
        title: 'Products · Mythic Chipworks',
        loadComponent: () => import('./features/products/product-list').then((m) => m.ProductList),
      },
      {
        path: 'products/:id',
        title: 'Product · Mythic Chipworks',
        loadComponent: () => import('./features/products/product-detail').then((m) => m.ProductDetail),
      },
      placeholder('customers', 'Customers'),
      placeholder('customers/:id', 'Customer'),
      placeholder('suppliers', 'Suppliers'),
      placeholder('suppliers/:id', 'Supplier'),
      placeholder('invoices', 'Sales invoices'),
      placeholder('invoices/:id', 'Sales invoice'),
      placeholder('deliveries', 'Supplier deliveries'),
      placeholder('deliveries/:id', 'Supplier delivery'),
      placeholder('stock-movements', 'Stock movements'),
    ],
  },
  { path: '**', redirectTo: '' },
];
