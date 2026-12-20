import { httpResource } from '@angular/common/http';
import { Component, input } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { AgGridAngular } from 'ag-grid-angular';
import type { ColDef } from 'ag-grid-community';
import type { DeliveryDetail as Detail, DeliveryLine } from '../../core/api/documents';
import { formatDate, formatDateTime, formatEur } from '../../shared/format';
import { eurColumn, gridTheme, linkColumn, numberColumn, tabColDef } from '../../shared/grid';
import { StatCard } from '../../shared/stat-card';

/** One supplier delivery: supplier, reference, received lines and cost. */
@Component({
  selector: 'app-delivery-detail',
  imports: [AgGridAngular, MatCardModule, MatIconModule, MatProgressBarModule, RouterLink, StatCard],
  template: `
    <a class="inline-link back" routerLink="/deliveries"><mat-icon inline>arrow_back</mat-icon> Supplier deliveries</a>

    @if (detail.isLoading() && !detail.hasValue()) {
      <mat-progress-bar mode="indeterminate" />
    }
    @if (detail.error()) {
      <p class="error">This delivery could not be loaded.</p>
    }

    @if (detail.value(); as d) {
      <div class="page-header">
        <div>
          <h1>Delivery {{ d.delivery.deliveryNumber }}</h1>
          <div class="subtitle">
            Received {{ date(d.delivery.deliveryDate) }} by {{ d.delivery.receivedBy }} · entered {{ dateTime(d.delivery.createdAt) }}
          </div>
        </div>
      </div>

      <div class="stats">
        <app-stat-card label="Supplier" [small]="true"
                       [note]="d.delivery.supplierReference ? 'their reference ' + d.delivery.supplierReference : null">
          <a class="inline-link" [routerLink]="['/suppliers', d.delivery.supplierId]">{{ d.delivery.supplierName }}</a>
        </app-stat-card>
        <app-stat-card label="Total cost" [value]="eur(d.delivery.totalCost)" note="excl. VAT" />
        <app-stat-card label="Received" [value]="d.delivery.units + ' units'"
                       [note]="d.delivery.lineCount + ' products'" />
      </div>

      <mat-card appearance="outlined">
        <mat-card-content>
          <ag-grid-angular [theme]="theme" [rowData]="d.lines" [columnDefs]="columns"
                           [defaultColDef]="defaultColDef" [domLayout]="'autoHeight'" />
          <dl class="totals">
            <dt class="grand">Total cost excl. VAT</dt><dd class="grand">{{ eur(d.delivery.totalCost) }}</dd>
          </dl>
        </mat-card-content>
      </mat-card>
    }
  `,
  styles: `
    .back { display: inline-flex; align-items: center; gap: 4px; margin-bottom: 12px; }
    .subtitle { color: var(--mat-sys-on-surface-variant); margin-top: 4px; }
    .error { color: var(--mat-sys-error); }
    .stats { display: grid; grid-template-columns: 2fr 1fr 1fr; gap: 12px; margin-bottom: 16px; }
    .totals { display: grid; grid-template-columns: auto 140px; justify-content: end; gap: 6px 24px; margin: 16px 8px 4px; }
    dt { text-align: right; }
    dd { margin: 0; text-align: right; font-variant-numeric: tabular-nums; }
    .grand { font: var(--mat-sys-title-medium); }
  `,
})
export class DeliveryDetail {
  /** Route parameter :id, bound by the router. */
  readonly id = input.required<string>();

  protected readonly theme = gridTheme;
  protected readonly eur = formatEur;
  protected readonly date = formatDate;
  protected readonly dateTime = formatDateTime;

  protected readonly detail = httpResource<Detail>(() => `/api/deliveries/${this.id()}`);

  protected readonly defaultColDef = tabColDef;

  protected readonly columns: ColDef<DeliveryLine>[] = [
    { field: 'lineNo', headerName: '#', maxWidth: 70, ...numberColumn },
    { field: 'sku', headerName: 'SKU', minWidth: 175 },
    {
      field: 'productName',
      headerName: 'Product',
      flex: 3,
      ...linkColumn<DeliveryLine>((l) => ['/products', l.productId]),
    },
    { field: 'categoryName', headerName: 'Category', minWidth: 165 },
    { field: 'quantity', headerName: 'Qty', ...numberColumn },
    { field: 'unitCost', headerName: 'Unit cost', ...eurColumn, headerTooltip: 'Per unit, excl. VAT' },
    { field: 'lineCost', headerName: 'Line cost', ...eurColumn },
  ];
}
