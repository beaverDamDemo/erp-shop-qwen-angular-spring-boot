import { httpResource } from '@angular/common/http';
import { Component, computed, input } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { MatChipsModule } from '@angular/material/chips';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatTabsModule } from '@angular/material/tabs';
import { RouterLink } from '@angular/router';
import { AgGridAngular } from 'ag-grid-angular';
import type { ColDef } from 'ag-grid-community';
import type { BomLink, ProductDelivery, ProductDetail as Detail, ProductSale } from '../../core/api/products';
import { describeAttributes, formatDate, formatEur } from '../../shared/format';
import { dateColumn, eurColumn, gridTheme, linkColumn, numberColumn } from '../../shared/grid';

/** Product detail: the main screen. Header with stock and prices, specs, and history tabs. */
@Component({
  selector: 'app-product-detail',
  imports: [AgGridAngular, MatCardModule, MatChipsModule, MatIconModule, MatProgressBarModule, MatTabsModule, RouterLink],
  template: `
    <a class="inline-link back" routerLink="/products"><mat-icon inline>arrow_back</mat-icon> Products</a>

    @if (product.isLoading() && !product.hasValue()) {
      <mat-progress-bar mode="indeterminate" />
    }
    @if (product.error()) {
      <p class="error">This product could not be loaded.</p>
    }

    @if (product.value(); as p) {
      <div class="page-header">
        <div>
          <h1>{{ p.name }}</h1>
          <div class="subtitle">{{ p.sku }} · {{ p.brand }}</div>
        </div>
        <span class="spacer"></span>
        <mat-chip-set>
          <mat-chip>{{ p.categoryName }}</mat-chip>
          @if (!p.active) {
            <mat-chip>Inactive</mat-chip>
          }
        </mat-chip-set>
      </div>

      <div class="stats">
        <mat-card appearance="outlined">
          <mat-card-content>
            <div class="stat-label">Retail price</div>
            <div class="stat-value">{{ eur(p.price) }}</div>
            <div class="stat-note">incl. 20 % VAT</div>
          </mat-card-content>
        </mat-card>
        <mat-card appearance="outlined" [class.warn]="p.lowStock">
          <mat-card-content>
            <div class="stat-label">In stock</div>
            <div class="stat-value">
              {{ p.stockOnHand }}
              @if (p.lowStock) {
                <mat-icon class="warn-icon">warning</mat-icon>
              }
            </div>
            <div class="stat-note">{{ p.lowStock ? 'Low stock · ' : '' }}reorder at {{ p.reorderLevel }}</div>
          </mat-card-content>
        </mat-card>
        <mat-card appearance="outlined">
          <mat-card-content>
            @if (p.prebuilt) {
              <div class="stat-label">Parts value</div>
              <div class="stat-value">{{ parts.hasValue() ? eur(partsValue()) : '…' }}</div>
              <div class="stat-note">parts at retail prices</div>
            } @else {
              <div class="stat-label">Last purchase price</div>
              <div class="stat-value">{{ p.lastUnitCost == null ? '–' : eur(p.lastUnitCost) }}</div>
              <div class="stat-note">{{ p.lastDeliveryDate ? 'delivered ' + date(p.lastDeliveryDate) : 'never delivered' }}</div>
            }
          </mat-card-content>
        </mat-card>
        <mat-card appearance="outlined">
          <mat-card-content>
            <div class="stat-label">Sold, last 12 months</div>
            <div class="stat-value">{{ p.unitsSoldLast12Months }}</div>
            <div class="stat-note">{{ p.lastSaleDate ? 'last sale ' + date(p.lastSaleDate) : 'not sold yet' }}</div>
          </mat-card-content>
        </mat-card>
        <mat-card appearance="outlined">
          <mat-card-content>
            <div class="stat-label">{{ p.prebuilt ? 'Made by' : 'Default supplier' }}</div>
            <div class="stat-value small">
              @if (p.prebuilt) {
                Assembled in-house
              } @else if (p.defaultSupplier; as s) {
                <a class="inline-link" [routerLink]="['/suppliers', s.id]">{{ s.name }}</a>
              } @else {
                –
              }
            </div>
          </mat-card-content>
        </mat-card>
      </div>

      @if (specs().length || p.description) {
        <mat-card appearance="outlined" class="specs">
          <mat-card-header><mat-card-title>Specifications</mat-card-title></mat-card-header>
          <mat-card-content>
            @if (p.description) {
              <p>{{ p.description }}</p>
            }
            <dl>
              @for (a of specs(); track a.label) {
                <div><dt>{{ a.label }}</dt><dd>{{ a.value }}</dd></div>
              }
            </dl>
          </mat-card-content>
        </mat-card>
      }

      <mat-tab-group animationDuration="0ms" mat-stretch-tabs="false" class="tabs">
        <mat-tab [label]="'Deliveries (' + (deliveries.value()?.length ?? '…') + ')'">
          @if (p.prebuilt && deliveries.value()?.length === 0) {
            <p class="note">Pre-built PCs are assembled in-house from parts, not delivered by a supplier.</p>
          } @else {
            <ag-grid-angular class="tab-grid" [theme]="theme" [rowData]="deliveries.value() ?? []"
                             [columnDefs]="deliveryColumns" [defaultColDef]="defaultColDef" />
          }
        </mat-tab>
        <mat-tab [label]="'Sales history (' + (sales.value()?.length ?? '…') + ')'">
          <ag-grid-angular class="tab-grid" [theme]="theme" [rowData]="sales.value() ?? []"
                           [columnDefs]="saleColumns" [defaultColDef]="defaultColDef" />
        </mat-tab>
        @if (p.prebuilt) {
          <mat-tab [label]="'Parts (' + (parts.value()?.length ?? '…') + ')'">
            <ag-grid-angular class="tab-grid" [theme]="theme" [rowData]="parts.value() ?? []"
                             [columnDefs]="bomColumns" [defaultColDef]="defaultColDef" />
          </mat-tab>
        } @else {
          <mat-tab [label]="'Used in (' + (usedIn.value()?.length ?? '…') + ')'">
            @if (usedIn.value()?.length) {
              <ag-grid-angular class="tab-grid" [theme]="theme" [rowData]="usedIn.value() ?? []"
                               [columnDefs]="bomColumns" [defaultColDef]="defaultColDef" />
            } @else {
              <p class="note">No Mythic Chipworks pre-built PC uses this part.</p>
            }
          </mat-tab>
        }
      </mat-tab-group>
    }
  `,
  styles: `
    .back { display: inline-flex; align-items: center; gap: 4px; margin-bottom: 12px; }
    .subtitle { color: var(--mat-sys-on-surface-variant); margin-top: 4px; }
    .error { color: var(--mat-sys-error); }
    .stats { display: grid; grid-template-columns: repeat(auto-fit, minmax(190px, 1fr)); gap: 12px; margin-bottom: 16px; }
    .stat-label { color: var(--mat-sys-on-surface-variant); font: var(--mat-sys-label-large); }
    .stat-value { font: var(--mat-sys-headline-small); margin: 4px 0; display: flex; align-items: center; gap: 6px; }
    .stat-value.small { font: var(--mat-sys-title-medium); }
    .stat-note { color: var(--mat-sys-on-surface-variant); font: var(--mat-sys-body-small); }
    .warn { border-color: var(--mat-sys-error); }
    .warn .stat-value, .warn-icon { color: var(--mat-sys-error); }
    .specs { margin-bottom: 16px; }
    dl { display: grid; grid-template-columns: repeat(auto-fill, minmax(240px, 1fr)); gap: 8px 24px; margin: 8px 0 0; }
    dt { color: var(--mat-sys-on-surface-variant); font: var(--mat-sys-label-medium); }
    dd { margin: 0; font: var(--mat-sys-body-large); }
    .tabs { margin-top: 8px; }
    .tab-grid { display: block; height: 420px; margin-top: 12px; }
    .note { color: var(--mat-sys-on-surface-variant); margin: 12px 0; }
  `,
})
export class ProductDetail {
  /** Route parameter :id, bound by the router. */
  readonly id = input.required<string>();

  protected readonly theme = gridTheme;
  protected readonly eur = formatEur;
  protected readonly date = formatDate;

  protected readonly product = httpResource<Detail>(() => `/api/products/${this.id()}`);
  protected readonly deliveries = httpResource<ProductDelivery[]>(() => `/api/products/${this.id()}/deliveries`);
  protected readonly sales = httpResource<ProductSale[]>(() => `/api/products/${this.id()}/sales`);
  protected readonly parts = httpResource<BomLink[]>(() =>
    this.product.value()?.prebuilt ? `/api/products/${this.id()}/parts` : undefined,
  );
  protected readonly usedIn = httpResource<BomLink[]>(() =>
    this.product.value()?.prebuilt === false ? `/api/products/${this.id()}/used-in` : undefined,
  );

  protected readonly specs = computed(() => describeAttributes(this.product.value()?.attributes ?? {}));
  protected readonly partsValue = computed(() =>
    (this.parts.value() ?? []).reduce((sum, part) => sum + part.price * part.quantity, 0),
  );

  protected readonly defaultColDef: ColDef = { sortable: true, filter: true, resizable: true, flex: 1 };

  protected readonly deliveryColumns: ColDef<ProductDelivery>[] = [
    { field: 'deliveryDate', headerName: 'Date', ...dateColumn, sort: 'desc' },
    {
      field: 'deliveryNumber',
      headerName: 'Delivery',
      ...linkColumn<ProductDelivery>((d) => ['/deliveries', d.deliveryId]),
    },
    {
      field: 'supplierName',
      headerName: 'Supplier',
      flex: 2,
      ...linkColumn<ProductDelivery>((d) => ['/suppliers', d.supplierId]),
    },
    { field: 'supplierReference', headerName: 'Supplier ref.' },
    { field: 'quantity', headerName: 'Qty', ...numberColumn },
    { field: 'unitCost', headerName: 'Purchase price', ...eurColumn, headerTooltip: 'Per unit, excl. VAT' },
  ];

  protected readonly saleColumns: ColDef<ProductSale>[] = [
    { field: 'invoiceDate', headerName: 'Date', ...dateColumn, sort: 'desc' },
    {
      field: 'invoiceNumber',
      headerName: 'Invoice',
      ...linkColumn<ProductSale>((s) => ['/invoices', s.invoiceId]),
    },
    {
      field: 'customerName',
      headerName: 'Customer',
      flex: 2,
      ...linkColumn<ProductSale>((s) => ['/customers', s.customerId]),
    },
    { field: 'quantity', headerName: 'Qty', ...numberColumn },
    { field: 'unitPrice', headerName: 'Unit price', ...eurColumn },
    {
      field: 'discountPct',
      headerName: 'Discount',
      ...numberColumn,
      valueFormatter: (p) => (p.value ? `${p.value} %` : ''),
    },
    { field: 'lineTotal', headerName: 'Total', ...eurColumn },
  ];

  protected readonly bomColumns: ColDef<BomLink>[] = [
    { field: 'sku', headerName: 'SKU' },
    { field: 'name', headerName: 'Name', flex: 3, ...linkColumn<BomLink>((b) => ['/products', b.productId]) },
    { field: 'categoryName', headerName: 'Category' },
    { field: 'quantity', headerName: 'Qty', ...numberColumn },
    { field: 'price', headerName: 'Price', ...eurColumn },
    { field: 'stockOnHand', headerName: 'In stock', ...numberColumn },
  ];
}
