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
      {
        path: 'customers',
        title: 'Customers · Mythic Chipworks',
        loadComponent: () => import('./features/customers/customer-list').then((m) => m.CustomerList),
      },
      {
        path: 'customers/:id',
        title: 'Customer · Mythic Chipworks',
        loadComponent: () => import('./features/customers/customer-detail').then((m) => m.CustomerDetail),
      },
      {
        path: 'suppliers',
        title: 'Suppliers · Mythic Chipworks',
        loadComponent: () => import('./features/suppliers/supplier-list').then((m) => m.SupplierList),
      },
      {
        path: 'suppliers/:id',
        title: 'Supplier · Mythic Chipworks',
        loadComponent: () => import('./features/suppliers/supplier-detail').then((m) => m.SupplierDetail),
      },
      placeholder('invoices', 'Sales invoices'),
      placeholder('invoices/:id', 'Sales invoice'),
      placeholder('deliveries', 'Supplier deliveries'),
      placeholder('deliveries/:id', 'Supplier delivery'),
      placeholder('stock-movements', 'Stock movements'),
    ],
  },
  { path: '**', redirectTo: '' },
];
