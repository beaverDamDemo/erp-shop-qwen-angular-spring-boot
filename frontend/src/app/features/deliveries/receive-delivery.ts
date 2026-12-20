import { HttpClient, HttpErrorResponse, httpResource } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MAT_DATE_LOCALE, provideNativeDateAdapter } from '@angular/material/core';
import { MatAutocompleteModule, MatAutocompleteSelectedEvent } from '@angular/material/autocomplete';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatTooltipModule } from '@angular/material/tooltip';
import { Router, RouterLink } from '@angular/router';
import type { SupplierSummary } from '../../core/api/partners';
import type { Category, ProductDetail, ProductListItem } from '../../core/api/products';
import { formatDate, formatEur } from '../../shared/format';
import { toIsoDate } from '../../shared/list-state';
import { problemMessage } from '../../shared/problem';
import { type CreatedProduct, NewProductDialog, type NewProductData } from './new-product-dialog';

interface Line {
  productId: number;
  sku: string;
  name: string;
  stockOnHand: number;
  quantity: number | null;
  unitCost: number | null;
  /** Last price paid for the product (any supplier), used to pre-fill and as a hint. */
  lastCost: number | null;
  lastDeliveryDate: string | null;
  isNew: boolean;
}

/**
 * Receive goods from a supplier: pick the supplier and date, add products (search, or create a new one),
 * enter quantities and purchase prices, save. Saving raises the stock of every product on it.
 */
@Component({
  selector: 'app-receive-delivery',
  // Dates as day/month/year, like the rest of the (EU) shop.
  providers: [provideNativeDateAdapter(), { provide: MAT_DATE_LOCALE, useValue: 'en-GB' }],
  imports: [
    FormsModule,
    MatAutocompleteModule,
    MatButtonModule,
    MatCardModule,
    MatDatepickerModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
    MatTooltipModule,
    RouterLink,
  ],
  template: `
    <a class="inline-link back" routerLink="/deliveries"><mat-icon inline>arrow_back</mat-icon> Supplier deliveries</a>

    <div class="page-header">
      <div>
        <h1>Receive delivery</h1>
        <div class="subtitle">Enter the goods a supplier brought in. Saving adds them to stock.</div>
      </div>
    </div>

    <mat-card appearance="outlined" class="section">
      <mat-card-content class="header-fields">
        <mat-form-field appearance="outline">
          <mat-label>Supplier</mat-label>
          <mat-select [(ngModel)]="supplierId" required>
            @for (s of suppliers.value() ?? []; track s.id) {
              <mat-option [value]="s.id">{{ s.name }}</mat-option>
            }
          </mat-select>
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Delivery date</mat-label>
          <input matInput [matDatepicker]="picker" [(ngModel)]="deliveryDate" [max]="today" required />
          <mat-datepicker-toggle matIconSuffix [for]="picker" />
          <mat-datepicker #picker />
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Supplier's delivery note no.</mat-label>
          <input matInput [(ngModel)]="supplierReference" maxlength="50" placeholder="optional" />
        </mat-form-field>
      </mat-card-content>
    </mat-card>

    <mat-card appearance="outlined" class="section">
      <mat-card-content>
        <div class="add-row">
          <mat-form-field appearance="outline" subscriptSizing="dynamic" class="product-search">
            <mat-label>Add product</mat-label>
            <mat-icon matPrefix>add_shopping_cart</mat-icon>
            <input matInput [ngModel]="query()" (ngModelChange)="query.set($event)" [matAutocomplete]="auto"
                   placeholder="Search by name, SKU or brand" />
            <mat-autocomplete #auto="matAutocomplete" [displayWith]="clearOnPick" (optionSelected)="pick($event)">
              @for (p of matches(); track p.id) {
                <mat-option [value]="p">
                  <span class="opt-name">{{ p.name }}</span>
                  <span class="opt-meta">{{ p.sku }} · in stock {{ p.stockOnHand }}</span>
                </mat-option>
              }
              @if (queryText().length >= 2 && matches().length === 0) {
                <mat-option disabled>No product matches. Use “New product” for an item never stocked before.</mat-option>
              }
            </mat-autocomplete>
          </mat-form-field>
          <button mat-stroked-button type="button" (click)="newProduct()" [disabled]="!categories.hasValue()">
            <mat-icon>add</mat-icon>New product
          </button>
        </div>

        @if (lines().length === 0) {
          <p class="empty">No products yet. Search above to add the first one.</p>
        } @else {
          <table class="lines">
            <thead>
              <tr>
                <th class="num">#</th>
                <th>Product</th>
                <th class="num">In stock now</th>
                <th class="input-col">Quantity</th>
                <th class="input-col">Unit cost (excl. VAT)</th>
                <th class="num">Line cost</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              @for (line of lines(); track line.productId; let i = $index) {
                <tr>
                  <td class="num">{{ i + 1 }}</td>
                  <td>
                    <div class="line-name">
                      {{ line.name }}
                      @if (line.isNew) {
                        <span class="badge">new</span>
                      }
                    </div>
                    <div class="line-meta">{{ line.sku }}</div>
                  </td>
                  <td class="num">{{ line.stockOnHand }}</td>
                  <td class="input-col">
                    <input class="cell-input" type="number" min="1" step="1" [ngModel]="line.quantity"
                           (ngModelChange)="update(i, { quantity: $event })" [class.invalid]="!qtyOk(line)"
                           aria-label="Quantity" />
                  </td>
                  <td class="input-col">
                    <input class="cell-input" type="number" min="0" step="0.01" [ngModel]="line.unitCost"
                           (ngModelChange)="update(i, { unitCost: $event })" [class.invalid]="!costOk(line)"
                           aria-label="Unit cost" />
                    <div class="line-meta">
                      @if (line.lastCost != null) {
                        last paid {{ eur(line.lastCost) }}, {{ date(line.lastDeliveryDate) }}
                      } @else {
                        no earlier purchase
                      }
                    </div>
                  </td>
                  <td class="num">{{ costOk(line) && qtyOk(line) ? eur(line.quantity! * line.unitCost!) : '–' }}</td>
                  <td>
                    <button mat-icon-button type="button" matTooltip="Remove line" (click)="remove(i)">
                      <mat-icon>delete</mat-icon>
                    </button>
                  </td>
                </tr>
              }
            </tbody>
            <tfoot>
              <tr>
                <td></td>
                <td>{{ lines().length }} products</td>
                <td></td>
                <td class="input-col strong">{{ totals().units }} units</td>
                <td></td>
                <td class="num strong">{{ eur(totals().cost) }}</td>
                <td></td>
              </tr>
            </tfoot>
          </table>
        }
      </mat-card-content>
    </mat-card>

    @if (error()) {
      <p class="error">{{ error() }}</p>
    }

    <div class="actions">
      <a mat-button routerLink="/deliveries">Cancel</a>
      <button mat-flat-button type="button" [disabled]="!valid() || saving()" (click)="save()">
        <mat-icon>inventory</mat-icon>Receive {{ totals().units }} units into stock
      </button>
    </div>
  `,
  styles: `
    .back { display: inline-flex; align-items: center; gap: 4px; margin-bottom: 12px; }
    .subtitle { color: var(--mat-sys-on-surface-variant); margin-top: 4px; }
    .section { margin-bottom: 16px; }
    .header-fields { display: grid; grid-template-columns: 2fr 1fr 1fr; gap: 12px; padding-top: 16px; }
    .add-row { display: flex; align-items: center; gap: 12px; margin: 8px 0 16px; }
    .product-search { flex: 1; max-width: 640px; }
    .opt-name { display: block; }
    .opt-meta { display: block; font: var(--mat-sys-body-small); color: var(--mat-sys-on-surface-variant); }
    .empty { color: var(--mat-sys-on-surface-variant); }
    table.lines { width: 100%; border-collapse: collapse; }
    .lines th { text-align: left; font: var(--mat-sys-label-large); color: var(--mat-sys-on-surface-variant);
                padding: 8px; border-bottom: 1px solid var(--mat-sys-outline-variant); }
    .lines td { padding: 8px; border-bottom: 1px solid var(--mat-sys-outline-variant); vertical-align: top; }
    .lines tfoot td { border-bottom: none; padding-top: 12px; }
    .num { text-align: right; font-variant-numeric: tabular-nums; white-space: nowrap; }
    th.num { text-align: right; }
    .input-col { width: 170px; }
    .cell-input { width: 120px; padding: 8px; font: inherit; border: 1px solid var(--mat-sys-outline);
                  border-radius: 4px; background: var(--mat-sys-surface); text-align: right; }
    .cell-input:focus { outline: 2px solid var(--mat-sys-primary); border-color: transparent; }
    .cell-input.invalid { border-color: var(--mat-sys-error); }
    .line-name { font: var(--mat-sys-body-large); display: flex; align-items: center; gap: 8px; }
    .line-meta { font: var(--mat-sys-body-small); color: var(--mat-sys-on-surface-variant); margin-top: 2px; }
    .badge { font: var(--mat-sys-label-small); background: var(--mat-sys-tertiary-container);
             color: var(--mat-sys-on-tertiary-container); border-radius: 8px; padding: 1px 6px; }
    .strong { font-weight: 500; }
    .error { color: var(--mat-sys-error); }
    .actions { display: flex; justify-content: flex-end; gap: 12px; margin-bottom: 24px; }
  `,
})
export class ReceiveDelivery {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);

  protected readonly eur = formatEur;
  protected readonly date = formatDate;
  protected readonly today = new Date();

  protected readonly suppliers = httpResource<SupplierSummary[]>(() => '/api/suppliers');
  protected readonly categories = httpResource<Category[]>(() => '/api/categories');
  protected readonly products = httpResource<ProductListItem[]>(() => '/api/products');

  protected readonly supplierId = signal<number | null>(null);
  protected readonly deliveryDate = signal<Date | null>(new Date());
  protected readonly supplierReference = signal('');
  protected readonly query = signal<string | ProductListItem>('');
  protected readonly lines = signal<Line[]>([]);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);

  /** The typed search text (the autocomplete briefly puts the picked product object in the model). */
  protected readonly queryText = computed(() => {
    const q = this.query();
    return typeof q === 'string' ? q.trim() : '';
  });

  /** Up to 20 parts matching every word typed; pre-built PCs are assembled, never delivered. */
  protected readonly matches = computed(() => {
    const q = this.queryText();
    if (q.length < 2) return [];
    const words = q.toLowerCase().split(/\s+/).filter(Boolean);
    return (this.products.value() ?? [])
      .filter((p) => !p.prebuilt && words.every((w) => `${p.name} ${p.sku} ${p.brand}`.toLowerCase().includes(w)))
      .slice(0, 20);
  });

  protected readonly totals = computed(() =>
    this.lines().reduce(
      (t, l) => ({
        units: t.units + (this.qtyOk(l) ? l.quantity! : 0),
        cost: t.cost + (this.qtyOk(l) && this.costOk(l) ? l.quantity! * l.unitCost! : 0),
      }),
      { units: 0, cost: 0 },
    ),
  );

  protected readonly valid = computed(
    () =>
      this.supplierId() != null &&
      this.deliveryDate() != null &&
      this.lines().length > 0 &&
      this.lines().every((l) => this.qtyOk(l) && this.costOk(l)),
  );

  /** The search box empties once a product is picked; the product goes to the lines below. */
  protected readonly clearOnPick = () => '';

  protected qtyOk(line: Line): boolean {
    return line.quantity != null && Number.isInteger(line.quantity) && line.quantity >= 1 && line.quantity <= 10000;
  }

  protected costOk(line: Line): boolean {
    return line.unitCost != null && line.unitCost >= 0;
  }

  protected pick(event: MatAutocompleteSelectedEvent): void {
    const p = event.option.value as ProductListItem;
    this.query.set('');
    this.addLine({ productId: p.id, sku: p.sku, name: p.name, stockOnHand: p.stockOnHand, isNew: false });
  }

  protected newProduct(): void {
    this.dialog
      .open<NewProductDialog, NewProductData, CreatedProduct>(NewProductDialog, {
        data: {
          categories: this.categories.value() ?? [],
          supplierId: this.supplierId(),
          name: this.queryText(),
        },
        autoFocus: 'first-tabbable',
      })
      .afterClosed()
      .subscribe((created) => {
        if (!created) return;
        this.query.set('');
        this.products.reload();
        this.addLine({ productId: created.id, sku: created.sku, name: created.name, stockOnHand: 0, isNew: true });
      });
  }

  /** Adds a product, or one more unit if it is already on the delivery. Pre-fills the last price paid. */
  private addLine(p: Pick<Line, 'productId' | 'sku' | 'name' | 'stockOnHand' | 'isNew'>): void {
    const existing = this.lines().findIndex((l) => l.productId === p.productId);
    if (existing >= 0) {
      const qty = this.lines()[existing].quantity ?? 0;
      this.update(existing, { quantity: qty + 1 });
      return;
    }
    this.lines.update((lines) => [...lines, { ...p, quantity: 1, unitCost: null, lastCost: null, lastDeliveryDate: null }]);
    if (p.isNew) return;
    this.http.get<ProductDetail>(`/api/products/${p.productId}`).subscribe((detail) => {
      this.lines.update((lines) =>
        lines.map((l) =>
          l.productId === p.productId
            ? {
                ...l,
                lastCost: detail.lastUnitCost,
                lastDeliveryDate: detail.lastDeliveryDate,
                unitCost: l.unitCost ?? detail.lastUnitCost,
              }
            : l,
        ),
      );
    });
  }

  protected update(index: number, patch: Partial<Line>): void {
    this.lines.update((lines) => lines.map((l, i) => (i === index ? { ...l, ...patch } : l)));
  }

  protected remove(index: number): void {
    this.lines.update((lines) => lines.filter((_, i) => i !== index));
  }

  protected save(): void {
    if (!this.valid()) return;
    this.saving.set(true);
    this.error.set(null);
    this.http
      .post<{ id: number; deliveryNumber: string }>('/api/deliveries', {
        supplierId: this.supplierId(),
        deliveryDate: toIsoDate(this.deliveryDate()!),
        supplierReference: this.supplierReference(),
        lines: this.lines().map((l) => ({ productId: l.productId, quantity: l.quantity, unitCost: l.unitCost })),
      })
      .subscribe({
        next: (res) => {
          this.snackBar.open(`Delivery ${res.deliveryNumber} received, ${this.totals().units} units added to stock.`,
            'OK', { duration: 6000 });
          this.router.navigate(['/deliveries', res.id]);
        },
        error: (e: HttpErrorResponse) => {
          this.saving.set(false);
          this.error.set(problemMessage(e, 'The delivery could not be saved.'));
        },
      });
  }
}
