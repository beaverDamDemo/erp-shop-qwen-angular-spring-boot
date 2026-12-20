import { httpResource } from '@angular/common/http';
import { Component, input } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { MatChipsModule } from '@angular/material/chips';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { AgGridAngular } from 'ag-grid-angular';
import type { ColDef } from 'ag-grid-community';
import type { InvoiceDetail as Detail, InvoiceLine } from '../../core/api/documents';
import { formatCode, formatDate, formatDateTime, formatEur } from '../../shared/format';
import { eurColumn, gridTheme, linkColumn, numberColumn, tabColDef } from '../../shared/grid';
import { StatCard } from '../../shared/stat-card';

/** One sales invoice: customer, status, lines and totals. */
@Component({
  selector: 'app-invoice-detail',
  imports: [AgGridAngular, MatCardModule, MatChipsModule, MatIconModule, MatProgressBarModule, RouterLink, StatCard],
  template: `
    <a class="inline-link back" routerLink="/invoices"><mat-icon inline>arrow_back</mat-icon> Sales invoices</a>

    @if (detail.isLoading() && !detail.hasValue()) {
      <mat-progress-bar mode="indeterminate" />
    }
    @if (detail.error()) {
      <p class="error">This invoice could not be loaded.</p>
    }

    @if (detail.value(); as d) {
      <div class="page-header">
        <div>
          <h1>Invoice {{ d.invoice.invoiceNumber }}</h1>
          <div class="subtitle">
            {{ date(d.invoice.invoiceDate) }} · created by {{ d.invoice.createdBy }}, {{ dateTime(d.invoice.createdAt) }}
          </div>
        </div>
        <span class="spacer"></span>
        <mat-chip-set>
          <mat-chip [class.chip-open]="d.invoice.status === 'OPEN'">
            <mat-icon matChipAvatar>{{ d.invoice.status === 'OPEN' ? 'schedule' : 'check_circle' }}</mat-icon>
            {{ d.invoice.status === 'OPEN' ? 'Unpaid' : 'Paid' }}
          </mat-chip>
          <mat-chip>{{ code(d.invoice.paymentMethod) }}</mat-chip>
        </mat-chip-set>
      </div>

      <div class="stats">
        <app-stat-card label="Customer" [small]="true" [note]="d.invoice.customerNumber + ' · ' + code(d.invoice.customerType)">
          <a class="inline-link" [routerLink]="['/customers', d.invoice.customerId]">{{ d.invoice.customerName }}</a>
        </app-stat-card>
        <app-stat-card label="Total incl. VAT" [value]="eur(d.invoice.totalGross)"
                       [note]="d.invoice.units + ' units on ' + d.invoice.lineCount + ' lines'" />
        <app-stat-card label="Payment" [value]="code(d.invoice.paymentMethod)" [small]="true"
                       [note]="d.invoice.status === 'OPEN' ? 'not paid yet' : 'paid'" [warn]="d.invoice.status === 'OPEN'" />
      </div>

      <mat-card appearance="outlined">
        <mat-card-content>
          <ag-grid-angular [theme]="theme" [rowData]="d.lines" [columnDefs]="columns"
                           [defaultColDef]="defaultColDef" [domLayout]="'autoHeight'" />
          <dl class="totals">
            <dt>Net</dt><dd>{{ eur(d.invoice.totalNet) }}</dd>
            <dt>VAT 20 %</dt><dd>{{ eur(d.invoice.totalVat) }}</dd>
            <dt class="grand">Total</dt><dd class="grand">{{ eur(d.invoice.totalGross) }}</dd>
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
    .chip-open { --mat-chip-label-text-color: var(--mat-sys-error); --mat-chip-with-avatar-avatar-color: var(--mat-sys-error); }
    .totals { display: grid; grid-template-columns: auto 140px; justify-content: end; gap: 6px 24px; margin: 16px 8px 4px; }
    dt { color: var(--mat-sys-on-surface-variant); text-align: right; }
    dd { margin: 0; text-align: right; font-variant-numeric: tabular-nums; }
    .grand { font: var(--mat-sys-title-medium); color: var(--mat-sys-on-surface); }
  `,
})
export class InvoiceDetail {
  /** Route parameter :id, bound by the router. */
  readonly id = input.required<string>();

  protected readonly theme = gridTheme;
  protected readonly eur = formatEur;
  protected readonly date = formatDate;
  protected readonly dateTime = formatDateTime;
  protected readonly code = formatCode;

  protected readonly detail = httpResource<Detail>(() => `/api/invoices/${this.id()}`);

  protected readonly defaultColDef = tabColDef;

  protected readonly columns: ColDef<InvoiceLine>[] = [
    { field: 'lineNo', headerName: '#', maxWidth: 70, ...numberColumn },
    { field: 'sku', headerName: 'SKU', minWidth: 175 },
    {
      field: 'productName',
      headerName: 'Product',
      flex: 3,
      ...linkColumn<InvoiceLine>((l) => ['/products', l.productId]),
    },
    { field: 'quantity', headerName: 'Qty', ...numberColumn },
    { field: 'unitPrice', headerName: 'Unit price', ...eurColumn, headerTooltip: 'Incl. VAT, before discount' },
    {
      field: 'discountPct',
      headerName: 'Discount',
      ...numberColumn,
      valueFormatter: (p) => (p.value ? `${p.value} %` : ''),
    },
    { field: 'lineTotal', headerName: 'Line total', ...eurColumn },
  ];
}
