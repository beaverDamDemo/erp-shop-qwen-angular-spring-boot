import { httpResource } from '@angular/common/http';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AgGridAngular } from 'ag-grid-angular';
import type { ColDef, GridApi, IRowNode, RowClickedEvent } from 'ag-grid-community';
import type { DeliverySummary } from '../../core/api/documents';
import type { SupplierSummary } from '../../core/api/partners';
import { formatEur } from '../../shared/format';
import { dateColumn, eurColumn, gridTheme, linkColumn, listColDef, numberColumn } from '../../shared/grid';
import { PERIODS, periodStart, queryParam, syncQueryParams } from '../../shared/list-state';
import { PeriodSelect } from '../../shared/period-select';

/** Supplier deliveries (goods received) with period and supplier filters and a running total. */
@Component({
  selector: 'app-delivery-list',
  imports: [
    AgGridAngular,
    FormsModule,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressBarModule,
    MatSelectModule,
    PeriodSelect,
    RouterLink,
  ],
  template: `
    <div class="page-header">
      <h1>Supplier deliveries</h1>
      <span class="spacer"></span>
      <span class="summary">
        {{ shown().count }} deliveries · {{ shown().units }} units · <strong>{{ eur(shown().cost) }}</strong> excl. VAT
      </span>
      <a mat-flat-button routerLink="/deliveries/new"><mat-icon>add</mat-icon>Receive delivery</a>
    </div>

    <div class="filters">
      <mat-form-field appearance="outline" subscriptSizing="dynamic" class="search">
        <mat-label>Search</mat-label>
        <mat-icon matPrefix>search</mat-icon>
        <input matInput [ngModel]="search()" (ngModelChange)="search.set($event)"
               placeholder="Delivery number, supplier or reference" />
      </mat-form-field>
      <app-period-select [(period)]="period" />
      <mat-form-field appearance="outline" subscriptSizing="dynamic" class="supplier">
        <mat-label>Supplier</mat-label>
        <mat-select [ngModel]="supplierId()" (ngModelChange)="supplierId.set($event)">
          <mat-option [value]="''">All suppliers</mat-option>
          @for (s of suppliers.value() ?? []; track s.id) {
            <mat-option [value]="'' + s.id">{{ s.name }}</mat-option>
          }
        </mat-select>
      </mat-form-field>
    </div>

    @if (deliveries.isLoading()) {
      <mat-progress-bar mode="indeterminate" />
    }
    @if (deliveries.error()) {
      <p class="error">Could not load the deliveries. Is the backend running?</p>
    }

    <ag-grid-angular
      class="grid"
      [theme]="theme"
      [rowData]="deliveries.value() ?? []"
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
    .supplier { width: 300px; }
    .grid { flex: 1; min-height: 400px; }
    .error { color: var(--mat-sys-error); }
    :host ::ng-deep .clickable-row { cursor: pointer; }
  `,
})
export class DeliveryList {
  private readonly router = inject(Router);
  protected gridApi?: GridApi<DeliverySummary>;

  protected readonly theme = gridTheme;
  protected readonly eur = formatEur;
  protected readonly deliveries = httpResource<DeliverySummary[]>(() => '/api/deliveries');
  protected readonly suppliers = httpResource<SupplierSummary[]>(() => '/api/suppliers');

  private readonly params = inject(ActivatedRoute).snapshot.queryParamMap;
  protected readonly search = signal(this.params.get('search') ?? '');
  protected readonly supplierId = signal(this.params.get('supplier') ?? '');
  protected readonly period = signal(queryParam('period', PERIODS, 'all'));
  protected readonly shown = signal({ count: 0, units: 0, cost: 0 });

  protected readonly columns: ColDef<DeliverySummary>[] = [
    { field: 'deliveryDate', headerName: 'Date', width: 130, ...dateColumn, sort: 'desc' },
    {
      field: 'deliveryNumber',
      headerName: 'Delivery',
      width: 160,
      ...linkColumn<DeliverySummary>((d) => ['/deliveries', d.id]),
    },
    {
      field: 'supplierName',
      headerName: 'Supplier',
      flex: 2,
      minWidth: 260,
      ...linkColumn<DeliverySummary>((d) => ['/suppliers', d.supplierId]),
    },
    { field: 'supplierReference', headerName: 'Supplier ref.', width: 140 },
    { field: 'lineCount', headerName: 'Lines', width: 90, ...numberColumn },
    { field: 'units', headerName: 'Units', width: 90, ...numberColumn },
    { field: 'totalCost', headerName: 'Total cost', width: 130, ...eurColumn, headerTooltip: 'Excl. VAT' },
    { field: 'receivedBy', headerName: 'Received by', width: 130 },
  ];

  protected readonly defaultColDef = listColDef;

  constructor() {
    syncQueryParams(
      computed(() => ({
        search: this.search() || null,
        period: this.period() === 'all' ? null : this.period(),
        supplier: this.supplierId() || null,
      })),
    );
    effect(() => {
      this.period();
      this.supplierId();
      this.gridApi?.onFilterChanged();
    });
  }

  protected readonly isExternalFilterPresent = () => this.period() !== 'all' || this.supplierId() !== '';

  protected readonly doesExternalFilterPass = (node: IRowNode<DeliverySummary>) => {
    const d = node.data;
    if (!d) return false;
    const from = periodStart(this.period());
    if (from && d.deliveryDate < from) return false;
    if (this.supplierId() && String(d.supplierId) !== this.supplierId()) return false;
    return true;
  };

  protected updateSummary(): void {
    let count = 0;
    let units = 0;
    let cost = 0;
    this.gridApi?.forEachNodeAfterFilter((node) => {
      if (!node.data) return;
      count++;
      units += node.data.units;
      cost += node.data.totalCost;
    });
    this.shown.set({ count, units, cost });
  }

  protected open(event: RowClickedEvent<DeliverySummary>): void {
    if (event.data) this.router.navigate(['/deliveries', event.data.id]);
  }
}
