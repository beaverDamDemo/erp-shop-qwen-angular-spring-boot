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
import type { CustomerSummary } from '../../core/api/partners';
import { formatEur } from '../../shared/format';
import { codeColumn, dateColumn, eurColumn, gridTheme, linkColumn, listColDef, numberColumn } from '../../shared/grid';

type TypeFilter = 'all' | 'BUSINESS' | 'INDIVIDUAL';

/** Customers list with sales totals. */
@Component({
  selector: 'app-customer-list',
  imports: [
    AgGridAngular,
    FormsModule,
    MatButtonToggleModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressBarModule,
  ],
  template: `
    <div class="page-header">
      <h1>Customers</h1>
      <span class="spacer"></span>
      <span class="count">{{ shownCount() }} of {{ customers.value()?.length ?? 0 }} customers</span>
    </div>

    <div class="filters">
      <mat-form-field appearance="outline" subscriptSizing="dynamic" class="search">
        <mat-label>Search</mat-label>
        <mat-icon matPrefix>search</mat-icon>
        <input matInput [ngModel]="search()" (ngModelChange)="search.set($event)"
               placeholder="Name, number, city, e-mail…" />
      </mat-form-field>
      <mat-button-toggle-group [ngModel]="type()" (ngModelChange)="type.set($event)" hideSingleSelectionIndicator>
        <mat-button-toggle value="all">All</mat-button-toggle>
        <mat-button-toggle value="BUSINESS">Businesses</mat-button-toggle>
        <mat-button-toggle value="INDIVIDUAL">Individuals</mat-button-toggle>
      </mat-button-toggle-group>
    </div>

    @if (customers.isLoading()) {
      <mat-progress-bar mode="indeterminate" />
    }
    @if (customers.error()) {
      <p class="error">Could not load the customers. Is the backend running?</p>
    }

    <ag-grid-angular
      class="grid"
      [theme]="theme"
      [rowData]="customers.value() ?? []"
      [columnDefs]="columns"
      [defaultColDef]="defaultColDef"
      [quickFilterText]="search()"
      [isExternalFilterPresent]="isExternalFilterPresent"
      [doesExternalFilterPass]="doesExternalFilterPass"
      [rowClass]="'clickable-row'"
      (gridReady)="gridApi = $event.api"
      (modelUpdated)="shownCount.set(gridApi?.getDisplayedRowCount() ?? 0)"
      (rowClicked)="open($event)"
    />
  `,
  styles: `
    :host { display: flex; flex-direction: column; height: 100%; }
    .count { color: var(--mat-sys-on-surface-variant); }
    .filters { display: flex; flex-wrap: wrap; align-items: center; gap: 12px; margin-bottom: 16px; }
    .search { width: 340px; }
    .grid { flex: 1; min-height: 400px; }
    .error { color: var(--mat-sys-error); }
    :host ::ng-deep .clickable-row { cursor: pointer; }
    :host ::ng-deep .open-amount { color: var(--mat-sys-error); font-weight: 500; }
  `,
})
export class CustomerList {
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  protected gridApi?: GridApi<CustomerSummary>;

  protected readonly theme = gridTheme;
  protected readonly customers = httpResource<CustomerSummary[]>(() => '/api/customers');

  private readonly params = this.route.snapshot.queryParamMap;
  protected readonly search = signal(this.params.get('search') ?? '');
  protected readonly type = signal<TypeFilter>(
    this.params.get('type') === 'BUSINESS' ? 'BUSINESS' : this.params.get('type') === 'INDIVIDUAL' ? 'INDIVIDUAL' : 'all',
  );
  protected readonly shownCount = signal(0);

  private readonly queryParams = computed(() => ({
    search: this.search() || null,
    type: this.type() === 'all' ? null : this.type(),
  }));

  protected readonly columns: ColDef<CustomerSummary>[] = [
    { field: 'customerNumber', headerName: 'No.', width: 95 },
    {
      field: 'name',
      headerName: 'Name',
      flex: 3,
      minWidth: 200,
      ...linkColumn<CustomerSummary>((c) => ['/customers', c.id]),
    },
    { field: 'customerType', headerName: 'Type', width: 105, ...codeColumn },
    { field: 'email', headerName: 'E-mail', flex: 2, minWidth: 170 },
    { field: 'city', headerName: 'City', width: 115 },
    { field: 'country', headerName: 'Country', width: 130 },
    { field: 'invoiceCount', headerName: 'Invoices', width: 100, ...numberColumn },
    { field: 'totalGross', headerName: 'Total bought', width: 130, ...eurColumn },
    {
      field: 'openGross',
      headerName: 'Unpaid',
      width: 110,
      ...eurColumn,
      valueFormatter: (p) => (p.value ? formatEur(p.value) : ''),
      cellClassRules: { 'open-amount': (p) => (p.value ?? 0) > 0 },
    },
    { field: 'lastInvoiceDate', headerName: 'Last purchase', width: 150, ...dateColumn, sort: 'desc' },
  ];

  protected readonly defaultColDef = listColDef;

  constructor() {
    effect(() => {
      this.router.navigate([], { relativeTo: this.route, queryParams: this.queryParams(), replaceUrl: true });
    });
    effect(() => {
      this.type();
      this.gridApi?.onFilterChanged();
    });
  }

  protected readonly isExternalFilterPresent = () => this.type() !== 'all';

  protected readonly doesExternalFilterPass = (node: IRowNode<CustomerSummary>) =>
    !!node.data && node.data.customerType === this.type();

  protected open(event: RowClickedEvent<CustomerSummary>): void {
    if (event.data) this.router.navigate(['/customers', event.data.id]);
  }
}
