import { httpResource } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { Router } from '@angular/router';
import { AgGridAngular } from 'ag-grid-angular';
import type { ColDef, RowClickedEvent } from 'ag-grid-community';
import type { SupplierSummary } from '../../core/api/partners';
import { dateColumn, eurColumn, gridTheme, linkColumn, listColDef, numberColumn } from '../../shared/grid';

/** Suppliers list with purchase totals. Only a handful of rows, so no extra filters. */
@Component({
  selector: 'app-supplier-list',
  imports: [AgGridAngular, MatProgressBarModule],
  template: `
    <div class="page-header">
      <h1>Suppliers</h1>
    </div>

    @if (suppliers.isLoading()) {
      <mat-progress-bar mode="indeterminate" />
    }
    @if (suppliers.error()) {
      <p class="error">Could not load the suppliers. Is the backend running?</p>
    }

    <ag-grid-angular
      [theme]="theme"
      [rowData]="suppliers.value() ?? []"
      [columnDefs]="columns"
      [defaultColDef]="defaultColDef"
      [domLayout]="'autoHeight'"
      [rowClass]="'clickable-row'"
      (rowClicked)="open($event)"
    />
  `,
  styles: `
    .error { color: var(--mat-sys-error); }
    :host ::ng-deep .clickable-row { cursor: pointer; }
  `,
})
export class SupplierList {
  private readonly router = inject(Router);

  protected readonly theme = gridTheme;
  protected readonly suppliers = httpResource<SupplierSummary[]>(() => '/api/suppliers');

  protected readonly columns: ColDef<SupplierSummary>[] = [
    {
      field: 'name',
      headerName: 'Name',
      flex: 2,
      minWidth: 230,
      ...linkColumn<SupplierSummary>((s) => ['/suppliers', s.id]),
    },
    { field: 'contactName', headerName: 'Contact', flex: 1, minWidth: 140 },
    { field: 'email', headerName: 'E-mail', flex: 2, minWidth: 200 },
    { field: 'phone', headerName: 'Phone', width: 150 },
    {
      colId: 'location',
      headerName: 'Location',
      width: 170,
      valueGetter: (p) => (p.data ? [p.data.city, p.data.country].filter(Boolean).join(', ') : ''),
    },
    { field: 'deliveryCount', headerName: 'Deliveries', width: 110, ...numberColumn },
    { field: 'totalCost', headerName: 'Purchased', width: 125, ...eurColumn, headerTooltip: 'Excl. VAT' },
    { field: 'lastDeliveryDate', headerName: 'Last delivery', width: 135, ...dateColumn },
  ];

  protected readonly defaultColDef = listColDef;

  protected open(event: RowClickedEvent<SupplierSummary>): void {
    if (event.data) this.router.navigate(['/suppliers', event.data.id]);
  }
}
