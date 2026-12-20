import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/auth/auth.guard';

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
      {
        path: 'invoices',
        title: 'Sales invoices · Mythic Chipworks',
        loadComponent: () => import('./features/invoices/invoice-list').then((m) => m.InvoiceList),
      },
      {
        path: 'invoices/:id',
        title: 'Sales invoice · Mythic Chipworks',
        loadComponent: () => import('./features/invoices/invoice-detail').then((m) => m.InvoiceDetail),
      },
      {
        path: 'deliveries',
        title: 'Supplier deliveries · Mythic Chipworks',
        loadComponent: () => import('./features/deliveries/delivery-list').then((m) => m.DeliveryList),
      },
      {
        path: 'deliveries/new',
        title: 'Receive delivery · Mythic Chipworks',
        loadComponent: () => import('./features/deliveries/receive-delivery').then((m) => m.ReceiveDelivery),
      },
      {
        path: 'deliveries/:id',
        title: 'Supplier delivery · Mythic Chipworks',
        loadComponent: () => import('./features/deliveries/delivery-detail').then((m) => m.DeliveryDetail),
      },
      {
        path: 'stock-movements',
        title: 'Stock movements · Mythic Chipworks',
        loadComponent: () => import('./features/stock/stock-movement-list').then((m) => m.StockMovementList),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
