import { httpResource } from '@angular/common/http';
import { Component, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatTabsModule } from '@angular/material/tabs';
import { RouterLink } from '@angular/router';
import { AgGridAngular } from 'ag-grid-angular';
import type { ColDef } from 'ag-grid-community';
import type { SupplierDelivery, SupplierProduct, SupplierSummary } from '../../core/api/partners';
import { ContactCard } from '../../shared/contact-card';
import { formatDate, formatEur } from '../../shared/format';
import { dateColumn, eurColumn, gridTheme, linkColumn, numberColumn, tabColDef } from '../../shared/grid';
import { StatCard } from '../../shared/stat-card';

/** Supplier detail: purchase totals, contact details, deliveries and the products they supply. */
@Component({
  selector: 'app-supplier-detail',
  imports: [AgGridAngular, ContactCard, MatIconModule, MatProgressBarModule, MatTabsModule, RouterLink, StatCard],
  template: `
    <a class="inline-link back" routerLink="/suppliers"><mat-icon inline>arrow_back</mat-icon> Suppliers</a>

    @if (supplier.isLoading() && !supplier.hasValue()) {
      <mat-progress-bar mode="indeterminate" />
    }
    @if (supplier.error()) {
      <p class="error">This supplier could not be loaded.</p>
    }

    @if (supplier.value(); as s) {
      <div class="page-header">
        <div>
          <h1>{{ s.name }}</h1>
          <div class="subtitle">Supplier since {{ date(s.createdAt) }}</div>
        </div>
      </div>

      <div class="top">
        <div class="stats">
          <app-stat-card label="Purchased" [value]="eur(s.totalCost)" note="excl. VAT, all deliveries" />
          <app-stat-card label="Deliveries" [value]="s.deliveryCount" />
          <app-stat-card label="Last delivery" [value]="s.lastDeliveryDate ? date(s.lastDeliveryDate) : '–'" />
          <app-stat-card label="Default supplier for" [value]="s.defaultForProducts + ' products'" />
        </div>
        <app-contact-card [contact]="s" />
      </div>

      <mat-tab-group animationDuration="0ms" mat-stretch-tabs="false">
        <mat-tab [label]="'Deliveries (' + (deliveries.value()?.length ?? '…') + ')'">
          <ag-grid-angular class="tab-grid" [theme]="theme" [rowData]="deliveries.value() ?? []"
                           [columnDefs]="deliveryColumns" [defaultColDef]="defaultColDef" />
        </mat-tab>
        <mat-tab [label]="'Products delivered (' + (products.value()?.length ?? '…') + ')'">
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
  `,
})
export class SupplierDetail {
  /** Route parameter :id, bound by the router. */
  readonly id = input.required<string>();

  protected readonly theme = gridTheme;
  protected readonly eur = formatEur;
  protected readonly date = formatDate;

  protected readonly supplier = httpResource<SupplierSummary>(() => `/api/suppliers/${this.id()}`);
  protected readonly deliveries = httpResource<SupplierDelivery[]>(() => `/api/suppliers/${this.id()}/deliveries`);
  protected readonly products = httpResource<SupplierProduct[]>(() => `/api/suppliers/${this.id()}/products`);

  protected readonly defaultColDef = tabColDef;

  protected readonly deliveryColumns: ColDef<SupplierDelivery>[] = [
    { field: 'deliveryDate', headerName: 'Date', ...dateColumn, sort: 'desc' },
    {
      field: 'deliveryNumber',
      headerName: 'Delivery',
      ...linkColumn<SupplierDelivery>((d) => ['/deliveries', d.id]),
    },
    { field: 'supplierReference', headerName: 'Supplier ref.' },
    { field: 'receivedBy', headerName: 'Received by' },
    { field: 'lineCount', headerName: 'Lines', ...numberColumn },
    { field: 'units', headerName: 'Units', ...numberColumn },
    { field: 'totalCost', headerName: 'Total cost', ...eurColumn, headerTooltip: 'Excl. VAT' },
  ];

  protected readonly productColumns: ColDef<SupplierProduct>[] = [
    { field: 'sku', headerName: 'SKU', minWidth: 175 },
    {
      field: 'name',
      headerName: 'Product',
      flex: 3,
      ...linkColumn<SupplierProduct>((p) => ['/products', p.productId]),
    },
    { field: 'categoryName', headerName: 'Category', minWidth: 165 },
    { field: 'unitsDelivered', headerName: 'Delivered', ...numberColumn, headerTooltip: 'Units delivered, all deliveries' },
    { field: 'lastUnitCost', headerName: 'Last price', ...eurColumn, headerTooltip: 'Per unit, excl. VAT' },
    { field: 'lastDelivered', headerName: 'Last delivered', minWidth: 150, ...dateColumn },
    { field: 'stockOnHand', headerName: 'In stock', ...numberColumn },
  ];
}
