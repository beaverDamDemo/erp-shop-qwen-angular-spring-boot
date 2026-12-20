import { httpResource } from '@angular/common/http';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { ActivatedRoute, Router } from '@angular/router';
import { AgGridAngular } from 'ag-grid-angular';
import type { ColDef, GridApi, GridReadyEvent, IRowNode, RowClickedEvent } from 'ag-grid-community';
import type { Category, ProductListItem } from '../../core/api/products';
import { describeAttributes, summarizeAttributes } from '../../shared/format';
import { eurColumn, gridTheme, linkColumn, numberColumn } from '../../shared/grid';

type StockFilter = 'all' | 'low';
type TypeFilter = 'all' | 'prebuilt' | 'parts';

/** Products / inventory list. All rows load at once; filtering happens in the grid. */
@Component({
  selector: 'app-product-list',
  imports: [
    AgGridAngular,
    FormsModule,
    MatButtonToggleModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressBarModule,
    MatSelectModule,
  ],
  template: `
    <div class="page-header">
      <h1>Products</h1>
      <span class="spacer"></span>
      <span class="count">{{ shownCount() }} of {{ products.value()?.length ?? 0 }} products</span>
    </div>

    <div class="filters">
      <mat-form-field appearance="outline" subscriptSizing="dynamic" class="search">
        <mat-label>Search</mat-label>
        <mat-icon matPrefix>search</mat-icon>
        <input matInput [ngModel]="search()" (ngModelChange)="search.set($event)"
               placeholder="Name, SKU, brand or spec, e.g. white" />
      </mat-form-field>

      <mat-form-field appearance="outline" subscriptSizing="dynamic" class="category">
        <mat-label>Category</mat-label>
        <mat-select [ngModel]="category()" (ngModelChange)="category.set($event)">
          <mat-option [value]="''">All categories</mat-option>
          @for (c of categories.value() ?? []; track c.code) {
            <mat-option [value]="c.code">{{ c.name }} ({{ c.productCount }})</mat-option>
          }
        </mat-select>
      </mat-form-field>

      <mat-button-toggle-group [ngModel]="stock()" (ngModelChange)="stock.set($event)" hideSingleSelectionIndicator>
        <mat-button-toggle value="all">All stock</mat-button-toggle>
        <mat-button-toggle value="low">Low stock</mat-button-toggle>
      </mat-button-toggle-group>

      <mat-button-toggle-group [ngModel]="type()" (ngModelChange)="type.set($event)" hideSingleSelectionIndicator>
        <mat-button-toggle value="all">All types</mat-button-toggle>
        <mat-button-toggle value="parts">Parts</mat-button-toggle>
        <mat-button-toggle value="prebuilt">Pre-built PCs</mat-button-toggle>
      </mat-button-toggle-group>
    </div>

    @if (products.isLoading()) {
      <mat-progress-bar mode="indeterminate" />
    }
    @if (products.error()) {
      <p class="error">Could not load the products. Is the backend running?</p>
    }

    <ag-grid-angular
      class="grid"
      [theme]="theme"
      [rowData]="products.value() ?? []"
      [columnDefs]="columns"
      [defaultColDef]="defaultColDef"
      [quickFilterText]="search()"
      [isExternalFilterPresent]="isExternalFilterPresent"
      [doesExternalFilterPass]="doesExternalFilterPass"
      [getRowId]="rowId"
      [rowClass]="'clickable-row'"
      (gridReady)="onGridReady($event)"
      (modelUpdated)="updateCount()"
      (rowClicked)="open($event)"
    />
  `,
  styles: `
    :host { display: flex; flex-direction: column; height: 100%; }
    .count { color: var(--mat-sys-on-surface-variant); }
    .filters { display: flex; flex-wrap: wrap; align-items: center; gap: 12px; margin-bottom: 16px; }
    .search { width: 340px; }
    .category { width: 280px; }
    .grid { flex: 1; min-height: 400px; }
    .error { color: var(--mat-sys-error); }
    :host ::ng-deep .clickable-row { cursor: pointer; }
    :host ::ng-deep .low-stock { color: var(--mat-sys-error); font-weight: 500; }
  `,
})
export class ProductList {
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private gridApi?: GridApi<ProductListItem>;

  protected readonly theme = gridTheme;
  protected readonly products = httpResource<ProductListItem[]>(() => '/api/products');
  protected readonly categories = httpResource<Category[]>(() => '/api/categories');

  // Filter state starts from the URL (e.g. /products?stock=low from the overview) and is written back to it.
  private readonly params = this.route.snapshot.queryParamMap;
  protected readonly search = signal(this.params.get('search') ?? '');
  protected readonly category = signal(this.params.get('category') ?? '');
  protected readonly stock = signal<StockFilter>(this.params.get('stock') === 'low' ? 'low' : 'all');
  protected readonly type = signal<TypeFilter>(
    this.params.get('type') === 'prebuilt' ? 'prebuilt' : this.params.get('type') === 'parts' ? 'parts' : 'all',
  );
  protected readonly shownCount = signal(0);

  private readonly queryParams = computed(() => ({
    search: this.search() || null,
    category: this.category() || null,
    stock: this.stock() === 'all' ? null : this.stock(),
    type: this.type() === 'all' ? null : this.type(),
  }));

  protected readonly columns: ColDef<ProductListItem>[] = [
    { field: 'sku', headerName: 'SKU', width: 180 },
    {
      field: 'name',
      headerName: 'Name',
      flex: 3,
      minWidth: 300,
      ...linkColumn<ProductListItem>((p) => ['/products', p.id]),
    },
    { field: 'brand', headerName: 'Brand', width: 150 },
    { field: 'categoryName', headerName: 'Category', width: 190 },
    {
      colId: 'specs',
      headerName: 'Specs',
      flex: 2,
      minWidth: 220,
      sortable: false,
      valueGetter: (p) => (p.data ? summarizeAttributes(p.data.attributes) : ''),
      tooltipValueGetter: (p) =>
        p.data ? describeAttributes(p.data.attributes).map((a) => `${a.label}: ${a.value}`).join('\n') : '',
    },
    { field: 'price', headerName: 'Price', width: 120, ...eurColumn },
    {
      field: 'stockOnHand',
      headerName: 'In stock',
      width: 115,
      ...numberColumn,
      cellClassRules: { 'low-stock': (p) => !!p.data?.lowStock },
    },
    { field: 'reorderLevel', headerName: 'Reorder at', width: 135, ...numberColumn },
  ];

  protected readonly defaultColDef: ColDef = { sortable: true, filter: true, resizable: true };

  protected readonly rowId = (p: { data: ProductListItem }) => String(p.data.id);

  constructor() {
    effect(() => {
      this.router.navigate([], { relativeTo: this.route, queryParams: this.queryParams(), replaceUrl: true });
    });
    // Re-run the toggle/category filters whenever one changes.
    effect(() => {
      this.category();
      this.stock();
      this.type();
      this.gridApi?.onFilterChanged();
    });
  }

  protected readonly isExternalFilterPresent = () =>
    this.category() !== '' || this.stock() !== 'all' || this.type() !== 'all';

  protected readonly doesExternalFilterPass = (node: IRowNode<ProductListItem>) => {
    const p = node.data;
    if (!p) return false;
    if (this.category() && p.categoryCode !== this.category()) return false;
    if (this.stock() === 'low' && !p.lowStock) return false;
    if (this.type() === 'prebuilt' && !p.prebuilt) return false;
    if (this.type() === 'parts' && p.prebuilt) return false;
    return true;
  };

  protected onGridReady(event: GridReadyEvent<ProductListItem>): void {
    this.gridApi = event.api;
  }

  protected updateCount(): void {
    this.shownCount.set(this.gridApi?.getDisplayedRowCount() ?? 0);
  }

  protected open(event: RowClickedEvent<ProductListItem>): void {
    if (event.data) this.router.navigate(['/products', event.data.id]);
  }
}
