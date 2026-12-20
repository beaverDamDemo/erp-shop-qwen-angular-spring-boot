import { httpResource } from '@angular/common/http';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ActivatedRoute } from '@angular/router';
import { AgGridAngular } from 'ag-grid-angular';
import type { GridApi, IRowNode } from 'ag-grid-community';
import type { StockMovement } from '../../core/api/documents';
import { gridTheme, listColDef } from '../../shared/grid';
import { PERIODS, periodStart, queryParam, syncQueryParams, toIsoDate } from '../../shared/list-state';
import { PeriodSelect } from '../../shared/period-select';
import { stockMovementColumns } from './stock-movement-columns';

const KINDS = ['all', 'in', 'out', 'assembly'] as const;
type KindFilter = (typeof KINDS)[number];

/** The stock ledger: every stock change with its cause. */
@Component({
  selector: 'app-stock-movement-list',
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
      <h1>Stock movements</h1>
      <span class="spacer"></span>
      <span class="summary">
        {{ shown().count }} movements · <span class="qty-in">+{{ shown().in }}</span> in ·
        <span class="qty-out">−{{ shown().out }}</span> out
      </span>
    </div>

    <div class="filters">
      <mat-form-field appearance="outline" subscriptSizing="dynamic" class="search">
        <mat-label>Search</mat-label>
        <mat-icon matPrefix>search</mat-icon>
        <input matInput [ngModel]="search()" (ngModelChange)="search.set($event)"
               placeholder="Product, SKU, invoice or delivery number" />
      </mat-form-field>
      <app-period-select [(period)]="period" />
      <mat-button-toggle-group [ngModel]="kind()" (ngModelChange)="kind.set($event)" hideSingleSelectionIndicator>
        <mat-button-toggle value="all">All</mat-button-toggle>
        <mat-button-toggle value="in">Deliveries</mat-button-toggle>
        <mat-button-toggle value="out">Sales</mat-button-toggle>
        <mat-button-toggle value="assembly">Assembly</mat-button-toggle>
      </mat-button-toggle-group>
    </div>

    @if (movements.isLoading()) {
      <mat-progress-bar mode="indeterminate" />
    }
    @if (movements.error()) {
      <p class="error">Could not load the stock movements. Is the backend running?</p>
    }

    <ag-grid-angular
      class="grid"
      [theme]="theme"
      [rowData]="movements.value() ?? []"
      [columnDefs]="columns"
      [defaultColDef]="defaultColDef"
      [quickFilterText]="search()"
      [isExternalFilterPresent]="isExternalFilterPresent"
      [doesExternalFilterPass]="doesExternalFilterPass"
      (gridReady)="gridApi = $event.api"
      (modelUpdated)="updateSummary()"
    />
  `,
  styles: `
    :host { display: flex; flex-direction: column; height: 100%; }
    .summary { color: var(--mat-sys-on-surface-variant); }
    .filters { display: flex; flex-wrap: wrap; align-items: center; gap: 12px; margin-bottom: 16px; }
    .search { width: 340px; }
    .grid { flex: 1; min-height: 400px; }
    .error { color: var(--mat-sys-error); }
  `,
})
export class StockMovementList {
  protected gridApi?: GridApi<StockMovement>;

  protected readonly theme = gridTheme;
  protected readonly movements = httpResource<StockMovement[]>(() => '/api/stock-movements');

  protected readonly search = signal(inject(ActivatedRoute).snapshot.queryParamMap.get('search') ?? '');
  protected readonly period = signal(queryParam('period', PERIODS, 'all'));
  protected readonly kind = signal<KindFilter>(queryParam('kind', KINDS, 'all'));
  protected readonly shown = signal({ count: 0, in: 0, out: 0 });

  protected readonly columns = stockMovementColumns(true);
  protected readonly defaultColDef = listColDef;

  constructor() {
    syncQueryParams(
      computed(() => ({
        search: this.search() || null,
        period: this.period() === 'all' ? null : this.period(),
        kind: this.kind() === 'all' ? null : this.kind(),
      })),
    );
    effect(() => {
      this.period();
      this.kind();
      this.gridApi?.onFilterChanged();
    });
  }

  protected readonly isExternalFilterPresent = () => this.period() !== 'all' || this.kind() !== 'all';

  protected readonly doesExternalFilterPass = (node: IRowNode<StockMovement>) => {
    const m = node.data;
    if (!m) return false;
    const from = periodStart(this.period());
    if (from && toIsoDate(new Date(m.movedAt)) < from) return false;
    switch (this.kind()) {
      case 'in':
        return m.movementType === 'DELIVERY';
      case 'out':
        return m.movementType === 'SALE';
      case 'assembly':
        return m.movementType === 'ASSEMBLY_IN' || m.movementType === 'ASSEMBLY_OUT';
      default:
        return true;
    }
  };

  protected updateSummary(): void {
    let count = 0;
    let unitsIn = 0;
    let unitsOut = 0;
    this.gridApi?.forEachNodeAfterFilter((node) => {
      if (!node.data) return;
      count++;
      if (node.data.quantity > 0) unitsIn += node.data.quantity;
      else unitsOut -= node.data.quantity;
    });
    this.shown.set({ count, in: unitsIn, out: unitsOut });
  }
}
