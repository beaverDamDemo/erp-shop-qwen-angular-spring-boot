import { httpResource } from '@angular/common/http';
import { Component, computed, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { formatDate, formatEur } from '../../shared/format';
import { StatCard } from '../../shared/stat-card';
import { type DailySales, DailySalesChart } from './daily-sales-chart';

interface SalesFigure {
  invoices: number;
  units: number;
  gross: number;
}

interface Overview {
  today: string;
  salesToday: SalesFigure;
  salesLast7Days: SalesFigure;
  salesPrevious7Days: SalesFigure;
  unpaid: SalesFigure;
  lowStockCount: number;
  lowStock: {
    productId: number;
    sku: string;
    name: string;
    categoryName: string;
    stockOnHand: number;
    reorderLevel: number;
    supplierId: number | null;
    supplierName: string | null;
  }[];
  dailySalesLast30Days: DailySales[];
  latestInvoices: {
    id: number;
    invoiceNumber: string;
    invoiceDate: string;
    customerId: number;
    customerName: string;
    status: 'OPEN' | 'PAID';
    totalGross: number;
  }[];
  latestDeliveries: {
    id: number;
    deliveryNumber: string;
    deliveryDate: string;
    supplierId: number;
    supplierName: string;
    units: number;
    totalCost: number;
  }[];
}

/** Home overview: today's and this week's sales, what needs attention, and the latest documents. */
@Component({
  selector: 'app-home',
  imports: [
    DailySalesChart,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatProgressBarModule,
    RouterLink,
    StatCard,
  ],
  template: `
    <div class="page-header">
      <div>
        <h1>{{ greeting() }}, {{ firstName() }}</h1>
        <div class="subtitle">{{ todayLabel() }} · Mythic Chipworks</div>
      </div>
      <span class="spacer"></span>
      <a mat-flat-button routerLink="/deliveries/new"><mat-icon>add</mat-icon>Receive delivery</a>
    </div>

    @if (overview.isLoading() && !overview.hasValue()) {
      <mat-progress-bar mode="indeterminate" />
    }
    @if (overview.error()) {
      <p class="error">The overview could not be loaded. Is the backend running?</p>
    }

    @if (overview.value(); as o) {
      <div class="stats">
        <a class="card-link" routerLink="/invoices" [queryParams]="{ period: 'today' }">
          <app-stat-card label="Sales today" [value]="eur(o.salesToday.gross)"
                         [note]="count(o.salesToday.invoices, 'invoice') + ' · ' + count(o.salesToday.units, 'unit')" />
        </a>
        <a class="card-link" routerLink="/invoices" [queryParams]="{ period: '7d' }">
          <app-stat-card label="Sales, last 7 days" [value]="eur(o.salesLast7Days.gross)" [note]="weekChange()" />
        </a>
        <a class="card-link" routerLink="/invoices" [queryParams]="{ status: 'OPEN' }">
          <app-stat-card label="Unpaid invoices" [value]="eur(o.unpaid.gross)"
                         [note]="count(o.unpaid.invoices, 'invoice') + ' waiting for payment'" />
        </a>
        <a class="card-link" routerLink="/products" [queryParams]="{ stock: 'low' }">
          <app-stat-card label="Low stock" [value]="o.lowStockCount" [warn]="o.lowStockCount > 0"
                         note="products at or below reorder level" />
        </a>
      </div>

      <mat-card appearance="outlined" class="section">
        <mat-card-header>
          <mat-card-title>Sales per day, last 30 days</mat-card-title>
          <span class="spacer"></span>
          <a mat-button routerLink="/invoices" [queryParams]="{ period: '30d' }">Invoices</a>
        </mat-card-header>
        <mat-card-content>
          <app-daily-sales-chart [data]="o.dailySalesLast30Days" />
        </mat-card-content>
      </mat-card>

      <div class="columns">
        <mat-card appearance="outlined">
          <mat-card-header>
            <mat-card-title>Latest invoices</mat-card-title>
            <span class="spacer"></span>
            <a mat-button routerLink="/invoices">All</a>
          </mat-card-header>
          <mat-card-content>
            <ul class="rows">
              @for (i of o.latestInvoices; track i.id) {
                <li>
                  <div>
                    <a class="inline-link" [routerLink]="['/invoices', i.id]">{{ i.invoiceNumber }}</a>
                    <a class="sub-link" [routerLink]="['/customers', i.customerId]">{{ i.customerName }}</a>
                  </div>
                  <div class="right">
                    <div class="amount">{{ eur(i.totalGross) }}</div>
                    <div class="meta">
                      {{ date(i.invoiceDate) }}
                      @if (i.status === 'OPEN') {
                        · <span class="unpaid">unpaid</span>
                      }
                    </div>
                  </div>
                </li>
              }
            </ul>
          </mat-card-content>
        </mat-card>

        <mat-card appearance="outlined">
          <mat-card-header>
            <mat-card-title>Latest deliveries</mat-card-title>
            <span class="spacer"></span>
            <a mat-button routerLink="/deliveries">All</a>
          </mat-card-header>
          <mat-card-content>
            <ul class="rows">
              @for (d of o.latestDeliveries; track d.id) {
                <li>
                  <div>
                    <a class="inline-link" [routerLink]="['/deliveries', d.id]">{{ d.deliveryNumber }}</a>
                    <a class="sub-link" [routerLink]="['/suppliers', d.supplierId]">{{ d.supplierName }}</a>
                  </div>
                  <div class="right">
                    <div class="amount">{{ d.units }} units</div>
                    <div class="meta">{{ date(d.deliveryDate) }} · {{ eur(d.totalCost) }}</div>
                  </div>
                </li>
              }
            </ul>
          </mat-card-content>
        </mat-card>

        <mat-card appearance="outlined">
          <mat-card-header>
            <mat-card-title>Running low</mat-card-title>
            <span class="spacer"></span>
            <a mat-button routerLink="/products" [queryParams]="{ stock: 'low' }">All {{ o.lowStockCount }}</a>
          </mat-card-header>
          <mat-card-content>
            @if (o.lowStock.length === 0) {
              <p class="meta">Every product is above its reorder level.</p>
            }
            <ul class="rows">
              @for (p of o.lowStock; track p.productId) {
                <li>
                  <div class="name-cell">
                    <a class="inline-link" [routerLink]="['/products', p.productId]">{{ p.name }}</a>
                    <span class="sub">{{ p.categoryName }}{{ p.supplierName ? ' · ' + p.supplierName : '' }}</span>
                  </div>
                  <div class="right">
                    <div class="amount" [class.unpaid]="p.stockOnHand === 0">{{ p.stockOnHand === 0 ? 'Out of stock' : p.stockOnHand + ' left' }}</div>
                    <div class="meta">reorder at {{ p.reorderLevel }}</div>
                  </div>
                </li>
              }
            </ul>
          </mat-card-content>
        </mat-card>
      </div>
    }
  `,
  styles: `
    .subtitle { color: var(--mat-sys-on-surface-variant); margin-top: 4px; }
    .error { color: var(--mat-sys-error); }
    .stats { display: grid; grid-template-columns: repeat(auto-fit, minmax(190px, 1fr)); gap: 12px; margin-bottom: 16px; }
    .card-link { text-decoration: none; color: inherit; display: block; border-radius: 12px; }
    .card-link:hover app-stat-card, .card-link:focus-visible app-stat-card { filter: brightness(0.97); }
    .section { margin-bottom: 16px; }
    mat-card-header { align-items: center; }
    mat-card-header .spacer { flex: 1; }
    /* minmax(0, ...) lets long names shrink and ellipsize; narrower screens (or the assistant panel) wrap. */
    .columns { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 280px), 1fr)); gap: 12px; margin-bottom: 24px; }
    .rows { list-style: none; margin: 8px 0 0; padding: 0; }
    .rows li { display: flex; justify-content: space-between; gap: 12px; padding: 10px 0;
               border-bottom: 1px solid var(--mat-sys-outline-variant); }
    .rows li:last-child { border-bottom: none; }
    .rows li > div:first-child { display: flex; flex-direction: column; min-width: 0; }
    .sub-link, .sub { color: var(--mat-sys-on-surface-variant); font: var(--mat-sys-body-small); text-decoration: none;
                      overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .sub-link:hover { text-decoration: underline; }
    .name-cell .inline-link { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .right { text-align: right; flex-shrink: 0; }
    .amount { font-variant-numeric: tabular-nums; font-weight: 500; }
    .meta { color: var(--mat-sys-on-surface-variant); font: var(--mat-sys-body-small); }
    .unpaid { color: var(--mat-sys-error); }
  `,
})
export class Home {
  private readonly auth = inject(AuthService);

  protected readonly eur = formatEur;
  protected readonly date = formatDate;
  protected readonly overview = httpResource<Overview>(() => '/api/overview');

  protected readonly firstName = computed(() => this.auth.user()?.displayName.split(' ')[0] ?? '');
  protected readonly greeting = computed(() => {
    const h = new Date().getHours();
    return h < 12 ? 'Good morning' : h < 18 ? 'Good afternoon' : 'Good evening';
  });
  protected readonly todayLabel = computed(() =>
    new Intl.DateTimeFormat('en-GB', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' }).format(new Date()),
  );

  /** "↓ 28 % vs previous 7 days (€5,653.79)", in words as well as the arrow. */
  protected readonly weekChange = computed(() => {
    const o = this.overview.value();
    if (!o) return '';
    const now = o.salesLast7Days.gross;
    const before = o.salesPrevious7Days.gross;
    if (before === 0) return `${this.count(o.salesLast7Days.invoices, 'invoice')}`;
    const pct = Math.round(((now - before) / before) * 100);
    const trend = pct === 0 ? 'same as' : pct > 0 ? `↑ ${pct} % up on` : `↓ ${-pct} % down on`;
    return `${trend} previous 7 days (${formatEur(before)})`;
  });

  protected count(n: number, word: string): string {
    return `${n} ${word}${n === 1 ? '' : 's'}`;
  }
}
