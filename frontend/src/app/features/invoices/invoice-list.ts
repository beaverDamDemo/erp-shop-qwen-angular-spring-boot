import { httpResource } from '@angular/common/http';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ActivatedRoute, Router } from '@angular/router';
import { AgGridAngular } from 'ag-grid-angular';
import type { ColDef, GridApi, IRowNode, RowClickedEvent } from 'ag-grid-community';
import type { InvoiceSummary } from '../../core/api/documents';
import { formatEur } from '../../shared/format';
import {
  codeColumn,
  dateColumn,
  eurColumn,
  gridTheme,
  linkColumn,
  listColDef,
  numberColumn,
} from '../../shared/grid';
import { PERIODS, periodStart, queryParam, syncQueryParams } from '../../shared/list-state';
import { PeriodSelect } from '../../shared/period-select';

const STATUSES = ['all', 'OPEN', 'PAID'] as const;
type StatusFilter = (typeof STATUSES)[number];

/** Sales invoices list with period and status filters and a running total. */
@Component({
  selector: 'app-invoice-list',
  imports: [
    AgGridAngular,
    FormsModule,
    MatButtonToggleModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressBarModule,
    PeriodSelect,
  ],
  template: `
    <div class="page-header">
      <h1>Sales invoices</h1>
      <span class="spacer"></span>
      <span class="summary">
        {{ shown().count }} invoices · <strong>{{ eur(shown().gross) }}</strong> incl. VAT · {{ eur(shown().net) }} net
      </span>
    </div>

    <div class="filters">
      <mat-form-field appearance="outline" subscriptSizing="dynamic" class="search">
        <mat-label>Search</mat-label>
        <mat-icon matPrefix>search</mat-icon>
        <input matInput [ngModel]="search()" (ngModelChange)="search.set($event)"
               placeholder="Invoice number or customer" />
      </mat-form-field>
      <app-period-select [(period)]="period" />
      <mat-button-toggle-group [ngModel]="status()" (ngModelChange)="status.set($event)" hideSingleSelectionIndicator>
        <mat-button-toggle value="all">All</mat-button-toggle>
        <mat-button-toggle value="OPEN">Unpaid</mat-button-toggle>
        <mat-button-toggle value="PAID">Paid</mat-button-toggle>
      </mat-button-toggle-group>
    </div>

    @if (invoices.isLoading()) {
      <mat-progress-bar mode="indeterminate" />
    }
    @if (invoices.error()) {
      <p class="error">Could not load the invoices. Is the backend running?</p>
    }

    <ag-grid-angular
      class="grid"
      [theme]="theme"
      [rowData]="invoices.value() ?? []"
      [columnDefs]="columns"
      [defaultColDef]="defaultColDef"
      [quickFilterText]="search()"
      [isExternalFilterPresent]="isExternalFilterPresent"
      [doesExternalFilterPass]="doesExternalFilterPass"
      [rowClass]="'clickable-row'"
      (gridReady)="gridApi = $event.api"
      (modelUpdated)="updateSummary()"
      (rowClicked)="open($event)"
    />
  `,
  styles: `
    :host { display: flex; flex-direction: column; height: 100%; }
    .summary { color: var(--mat-sys-on-surface-variant); }
    .summary strong { color: var(--mat-sys-on-surface); }
    .filters { display: flex; flex-wrap: wrap; align-items: center; gap: 12px; margin-bottom: 16px; }
    .search { width: 340px; }
    .grid { flex: 1; min-height: 400px; }
    .error { color: var(--mat-sys-error); }
    :host ::ng-deep .clickable-row { cursor: pointer; }
    :host ::ng-deep .status-open { color: var(--mat-sys-error); font-weight: 500; }
  `,
})
export class InvoiceList {
  private readonly router = inject(Router);
  protected gridApi?: GridApi<InvoiceSummary>;

  protected readonly theme = gridTheme;
  protected readonly eur = formatEur;
  protected readonly invoices = httpResource<InvoiceSummary[]>(() => '/api/invoices');

  protected readonly search = signal(inject(ActivatedRoute).snapshot.queryParamMap.get('search') ?? '');
  protected readonly period = signal(queryParam('period', PERIODS, 'all'));
  protected readonly status = signal<StatusFilter>(queryParam('status', STATUSES, 'all'));
  protected readonly shown = signal({ count: 0, gross: 0, net: 0 });

  protected readonly columns: ColDef<InvoiceSummary>[] = [
    { field: 'invoiceDate', headerName: 'Date', width: 130, ...dateColumn, sort: 'desc' },
    {
      field: 'invoiceNumber',
      headerName: 'Invoice',
      width: 165,
      ...linkColumn<InvoiceSummary>((i) => ['/invoices', i.id]),
    },
    {
      field: 'customerName',
      headerName: 'Customer',
      flex: 2,
      minWidth: 220,
      ...linkColumn<InvoiceSummary>((i) => ['/customers', i.customerId]),
    },
    {
      field: 'status',
      headerName: 'Status',
      width: 105,
      ...codeColumn,
      valueFormatter: (p) => (p.value === 'OPEN' ? 'Unpaid' : 'Paid'),
      cellClassRules: { 'status-open': (p) => p.value === 'OPEN' },
    },
    { field: 'paymentMethod', headerName: 'Payment', width: 140, ...codeColumn },
    { field: 'lineCount', headerName: 'Lines', width: 90, ...numberColumn },
    { field: 'units', headerName: 'Units', width: 90, ...numberColumn },
    { field: 'totalNet', headerName: 'Net', width: 120, ...eurColumn },
    { field: 'totalGross', headerName: 'Total', width: 125, ...eurColumn },
    { field: 'createdBy', headerName: 'Created by', width: 120 },
  ];

  protected readonly defaultColDef = listColDef;

  constructor() {
    syncQueryParams(
      computed(() => ({
        search: this.search() || null,
        period: this.period() === 'all' ? null : this.period(),
        status: this.status() === 'all' ? null : this.status(),
      })),
    );
    effect(() => {
      this.period();
      this.status();
      this.gridApi?.onFilterChanged();
    });
  }

  protected readonly isExternalFilterPresent = () => this.period() !== 'all' || this.status() !== 'all';

  protected readonly doesExternalFilterPass = (node: IRowNode<InvoiceSummary>) => {
    const i = node.data;
    if (!i) return false;
    const from = periodStart(this.period());
    if (from && i.invoiceDate < from) return false;
    if (this.status() !== 'all' && i.status !== this.status()) return false;
    return true;
  };

  protected updateSummary(): void {
    let count = 0;
    let gross = 0;
    let net = 0;
    this.gridApi?.forEachNodeAfterFilter((node) => {
      if (!node.data) return;
      count++;
      gross += node.data.totalGross;
      net += node.data.totalNet;
    });
    this.shown.set({ count, gross, net });
  }

  protected open(event: RowClickedEvent<InvoiceSummary>): void {
    if (event.data) this.router.navigate(['/invoices', event.data.id]);
  }
}
