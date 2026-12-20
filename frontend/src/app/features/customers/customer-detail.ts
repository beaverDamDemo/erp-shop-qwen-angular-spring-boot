import { httpResource } from '@angular/common/http';
import { Component, input } from '@angular/core';
import { MatChipsModule } from '@angular/material/chips';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatTabsModule } from '@angular/material/tabs';
import { RouterLink } from '@angular/router';
import { AgGridAngular } from 'ag-grid-angular';
import type { ColDef } from 'ag-grid-community';
import type { CustomerInvoice, CustomerProduct, CustomerSummary } from '../../core/api/partners';
import { ContactCard } from '../../shared/contact-card';
import { formatCode, formatDate, formatEur } from '../../shared/format';
import { codeColumn, dateColumn, eurColumn, gridTheme, linkColumn, numberColumn, tabColDef } from '../../shared/grid';
import { StatCard } from '../../shared/stat-card';

/** Customer detail: totals, contact details, invoices and the products they bought. */
@Component({
  selector: 'app-customer-detail',
  imports: [
    AgGridAngular,
    ContactCard,
    MatChipsModule,
    MatIconModule,
    MatProgressBarModule,
    MatTabsModule,
    RouterLink,
    StatCard,
  ],
  template: `
    <a class="inline-link back" routerLink="/customers"><mat-icon inline>arrow_back</mat-icon> Customers</a>

    @if (customer.isLoading() && !customer.hasValue()) {
      <mat-progress-bar mode="indeterminate" />
    }
    @if (customer.error()) {
      <p class="error">This customer could not be loaded.</p>
    }

    @if (customer.value(); as c) {
      <div class="page-header">
        <div>
          <h1>{{ c.name }}</h1>
          <div class="subtitle">{{ c.customerNumber }} · customer since {{ date(c.createdAt) }}</div>
        </div>
        <span class="spacer"></span>
        <mat-chip-set>
          <mat-chip>
            <mat-icon matChipAvatar>{{ c.customerType === 'BUSINESS' ? 'business' : 'person' }}</mat-icon>
            {{ code(c.customerType) }}
          </mat-chip>
        </mat-chip-set>
      </div>

      <div class="top">
        <div class="stats">
          <app-stat-card label="Total bought" [value]="eur(c.totalGross)" note="incl. VAT, all invoices" />
          <app-stat-card label="Invoices" [value]="c.invoiceCount" />
          <app-stat-card label="Unpaid" [value]="eur(c.openGross)" [warn]="c.openGross > 0"
                         [note]="c.openGross > 0 ? 'open invoices' : 'all paid'" />
          <app-stat-card label="Last purchase" [value]="c.lastInvoiceDate ? date(c.lastInvoiceDate) : '–'" />
        </div>
        <app-contact-card [contact]="c" />
      </div>

      <mat-tab-group animationDuration="0ms" mat-stretch-tabs="false">
        <mat-tab [label]="'Invoices (' + (invoices.value()?.length ?? '…') + ')'">
          <ag-grid-angular class="tab-grid" [theme]="theme" [rowData]="invoices.value() ?? []"
                           [columnDefs]="invoiceColumns" [defaultColDef]="defaultColDef" />
        </mat-tab>
        <mat-tab [label]="'Products bought (' + (products.value()?.length ?? '…') + ')'">
          <ag-grid-angular class="tab-grid" [theme]="theme" [rowData]="products.value() ?? []"
                           [columnDefs]="productColumns" [defaultColDef]="defaultColDef" />
        </mat-tab>
      </mat-tab-group>
    }
  `,
  styles: `
    .back { display: inline-flex; align-items: center; gap: 4px; margin-bottom: 12px; }
    .subtitle { color: var(--mat-sys-on-surface-variant); margin-top: 4px; }
    .error { color: var(--mat-sys-error); }
    .top { display: grid; grid-template-columns: 2fr 1fr; gap: 12px; margin-bottom: 16px; }
    .stats { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; }
    .tab-grid { display: block; height: 420px; margin-top: 12px; }
    :host ::ng-deep .status-open { color: var(--mat-sys-error); font-weight: 500; }
  `,
})
export class CustomerDetail {
  /** Route parameter :id, bound by the router. */
  readonly id = input.required<string>();

  protected readonly theme = gridTheme;
  protected readonly eur = formatEur;
  protected readonly date = formatDate;
  protected readonly code = formatCode;

  protected readonly customer = httpResource<CustomerSummary>(() => `/api/customers/${this.id()}`);
  protected readonly invoices = httpResource<CustomerInvoice[]>(() => `/api/customers/${this.id()}/invoices`);
  protected readonly products = httpResource<CustomerProduct[]>(() => `/api/customers/${this.id()}/products`);

  protected readonly defaultColDef = tabColDef;

  protected readonly invoiceColumns: ColDef<CustomerInvoice>[] = [
    { field: 'invoiceDate', headerName: 'Date', ...dateColumn, sort: 'desc' },
    {
      field: 'invoiceNumber',
      headerName: 'Invoice',
      ...linkColumn<CustomerInvoice>((i) => ['/invoices', i.id]),
    },
    {
      field: 'status',
      headerName: 'Status',
      ...codeColumn,
      cellClassRules: { 'status-open': (p) => p.value === 'OPEN' },
    },
    { field: 'paymentMethod', headerName: 'Payment', ...codeColumn },
    { field: 'lineCount', headerName: 'Lines', ...numberColumn },
    { field: 'units', headerName: 'Units', ...numberColumn },
    { field: 'totalNet', headerName: 'Net', ...eurColumn },
    { field: 'totalGross', headerName: 'Total incl. VAT', ...eurColumn },
  ];

  protected readonly productColumns: ColDef<CustomerProduct>[] = [
    { field: 'sku', headerName: 'SKU', minWidth: 175 },
    {
      field: 'name',
      headerName: 'Product',
      flex: 3,
      ...linkColumn<CustomerProduct>((p) => ['/products', p.productId]),
    },
    { field: 'categoryName', headerName: 'Category', minWidth: 165 },
    { field: 'quantity', headerName: 'Qty', ...numberColumn },
    { field: 'invoiceCount', headerName: 'Invoices', ...numberColumn },
    { field: 'totalGross', headerName: 'Total', ...eurColumn },
    { field: 'lastBought', headerName: 'Last bought', minWidth: 145, ...dateColumn, sort: 'desc' },
  ];
}
