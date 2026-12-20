import { Component, DestroyRef, ElementRef, computed, inject, input, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { formatDate, formatEur } from '../../shared/format';

export interface DailySales {
  date: string;
  invoices: number;
  gross: number;
}

interface Bar {
  day: DailySales;
  x: number;
  hitX: number;
  path: string | null;
  label: string;
}

const HEIGHT = 220;
const MARGIN = { top: 12, right: 8, bottom: 28, left: 64 };
const MAX_BAR = 24;
const RADIUS = 4;

const compactEur = new Intl.NumberFormat('en-IE', { style: 'currency', currency: 'EUR', notation: 'compact' });
const fullEur = new Intl.NumberFormat('en-IE', { style: 'currency', currency: 'EUR', maximumFractionDigits: 0 });
const shortDay = new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short' });

/**
 * Column chart of sales per day: one series, so one colour and no legend. Each day's column is a hover and
 * keyboard target with a tooltip; "Show table" lists the same numbers without hovering.
 */
@Component({
  selector: 'app-daily-sales-chart',
  imports: [MatButtonModule],
  template: `
    @if (!showTable()) {
      <div class="plot">
        <svg [attr.width]="width()" [attr.height]="height" role="img"
             [attr.aria-label]="'Sales per day, ' + rangeLabel() + '. Total ' + eur(total()) + '.'">
          @for (t of ticks(); track t.value) {
            <line class="grid" [attr.x1]="margin.left" [attr.x2]="width() - margin.right" [attr.y1]="t.y" [attr.y2]="t.y" />
            <text class="tick" [attr.x]="margin.left - 8" [attr.y]="t.y" text-anchor="end" dominant-baseline="middle">{{ t.label }}</text>
          }
          @for (b of bars(); track b.day.date; let i = $index) {
            @if (b.path) {
              <path class="bar" [class.active]="hover() === i" [attr.d]="b.path" />
            }
            @if (b.label) {
              <text class="tick" [attr.x]="b.x" [attr.y]="height - 8" text-anchor="middle">{{ b.label }}</text>
            }
            <rect class="hit" [attr.x]="b.hitX" [attr.y]="margin.top" [attr.width]="band()"
                  [attr.height]="plotHeight" tabindex="0" role="button"
                  [attr.aria-label]="ariaFor(b.day)"
                  (pointerenter)="hover.set(i)" (pointerleave)="hover.set(null)"
                  (focus)="hover.set(i)" (blur)="hover.set(null)" />
          }
        </svg>
        @if (hovered(); as h) {
          <div class="tooltip" [class.flip]="h.flip" [style.left.px]="h.edge" [style.top.px]="margin.top">
            <strong>{{ eur(h.day.gross) }}</strong>
            <span>{{ date(h.day.date) }}</span>
            <span>{{ h.day.invoices === 1 ? '1 invoice' : h.day.invoices + ' invoices' }}</span>
          </div>
        }
      </div>
    } @else {
      <div class="table-wrap">
        <table>
          <thead><tr><th>Date</th><th class="num">Invoices</th><th class="num">Sales incl. VAT</th></tr></thead>
          <tbody>
            @for (d of data(); track d.date) {
              <tr><td>{{ date(d.date) }}</td><td class="num">{{ d.invoices }}</td><td class="num">{{ eur(d.gross) }}</td></tr>
            }
          </tbody>
        </table>
      </div>
    }
    <div class="footer">
      <span class="muted">{{ rangeLabel() }} · {{ eur(total()) }} · {{ invoiceCount() }} invoices</span>
      <button mat-button type="button" (click)="showTable.set(!showTable())">
        {{ showTable() ? 'Show chart' : 'Show table' }}
      </button>
    </div>
  `,
  styles: `
    :host { display: block; }
    .plot { position: relative; }
    svg { display: block; overflow: visible; }
    .grid { stroke: var(--mat-sys-outline-variant); stroke-width: 1; }
    .tick { fill: var(--mat-sys-on-surface-variant); font: var(--mat-sys-body-small); }
    .bar { fill: var(--mat-sys-primary); transition: opacity 120ms; }
    .bar.active { opacity: 0.75; }
    .hit { fill: transparent; cursor: default; outline: none; }
    .hit:focus-visible { stroke: var(--mat-sys-primary); stroke-width: 2; }
    .tooltip { position: absolute; pointer-events: none; display: flex; flex-direction: column;
               gap: 2px; padding: 8px 10px; border-radius: 8px; background: var(--mat-sys-inverse-surface);
               color: var(--mat-sys-inverse-on-surface); font: var(--mat-sys-body-small); white-space: nowrap; z-index: 1; }
    .tooltip.flip { transform: translateX(-100%); }
    .tooltip strong { font: var(--mat-sys-title-small); }
    .footer { display: flex; align-items: center; justify-content: space-between; margin-top: 4px; }
    .muted { color: var(--mat-sys-on-surface-variant); font: var(--mat-sys-body-small); }
    .table-wrap { max-height: 260px; overflow: auto; }
    table { width: 100%; border-collapse: collapse; }
    th, td { padding: 6px 8px; border-bottom: 1px solid var(--mat-sys-outline-variant); text-align: left; }
    th { font: var(--mat-sys-label-large); color: var(--mat-sys-on-surface-variant); position: sticky; top: 0;
         background: var(--mat-sys-surface); }
    .num { text-align: right; font-variant-numeric: tabular-nums; }
  `,
})
export class DailySalesChart {
  readonly data = input.required<DailySales[]>();

  protected readonly height = HEIGHT;
  protected readonly margin = MARGIN;
  protected readonly plotHeight = HEIGHT - MARGIN.top - MARGIN.bottom;
  protected readonly eur = formatEur;
  protected readonly date = formatDate;

  protected readonly width = signal(800);
  protected readonly hover = signal<number | null>(null);
  protected readonly showTable = signal(false);

  constructor() {
    const host = inject(ElementRef<HTMLElement>).nativeElement as HTMLElement;
    const observer = new ResizeObserver(([entry]) => this.width.set(Math.max(320, entry.contentRect.width)));
    observer.observe(host);
    inject(DestroyRef).onDestroy(() => observer.disconnect());
  }

  protected readonly total = computed(() => this.data().reduce((s, d) => s + d.gross, 0));
  protected readonly invoiceCount = computed(() => this.data().reduce((s, d) => s + d.invoices, 0));
  protected readonly rangeLabel = computed(() => {
    const d = this.data();
    return d.length ? `${formatDate(d[0].date)} – ${formatDate(d[d.length - 1].date)}` : '';
  });

  /** Clean y-axis steps (1, 2 or 5 × a power of ten), about five of them. */
  private readonly scale = computed(() => {
    const max = Math.max(...this.data().map((d) => d.gross), 0);
    if (max === 0) return { top: 1000, step: 250 };
    const rough = max / 5;
    const pow = 10 ** Math.floor(Math.log10(rough));
    const step = [1, 2, 5, 10].map((m) => m * pow).find((s) => s >= rough)!;
    return { top: Math.ceil(max / step) * step, step };
  });

  private y(value: number): number {
    return MARGIN.top + this.plotHeight * (1 - value / this.scale().top);
  }

  protected readonly ticks = computed(() => {
    const { top, step } = this.scale();
    const compact = top >= 10_000;
    const ticks = [];
    for (let v = 0; v <= top + 1e-9; v += step) {
      ticks.push({ value: v, y: this.y(v), label: compact ? compactEur.format(v) : fullEur.format(v) });
    }
    return ticks;
  });

  protected readonly band = computed(() => (this.width() - MARGIN.left - MARGIN.right) / Math.max(1, this.data().length));

  protected readonly bars = computed<Bar[]>(() => {
    const data = this.data();
    const band = this.band();
    const barWidth = Math.min(MAX_BAR, band * 0.7);
    const base = this.y(0);
    return data.map((day, i) => {
      const hitX = MARGIN.left + i * band;
      const x = hitX + band / 2;
      const top = this.y(day.gross);
      const h = base - top;
      // A day without sales draws nothing; its hit area still answers on hover.
      let path: string | null = null;
      if (h > 0.5) {
        const r = Math.min(RADIUS, h, barWidth / 2);
        const left = x - barWidth / 2;
        const right = x + barWidth / 2;
        // Rounded at the data end (top), square at the baseline.
        path = `M${left},${base} V${top + r} Q${left},${top} ${left + r},${top} H${right - r} Q${right},${top} ${right},${top + r} V${base} Z`;
      }
      // Label every 7th day counting back from today, so the last column is always labelled.
      const label = (data.length - 1 - i) % 7 === 0 ? shortDay.format(new Date(`${day.date}T00:00:00`)) : '';
      return { day, x, hitX, path, label };
    });
  });

  protected readonly hovered = computed(() => {
    const i = this.hover();
    if (i == null) return null;
    const bar = this.bars()[i];
    // Beside the column, not over it, so the hovered bar stays visible; flipped to the left in the right third.
    const half = Math.min(MAX_BAR, this.band() * 0.7) / 2 + 6;
    const flip = bar.x > this.width() * 0.66;
    return { day: bar.day, flip, edge: flip ? bar.x - half : bar.x + half };
  });

  protected ariaFor(d: DailySales): string {
    return `${formatDate(d.date)}: ${formatEur(d.gross)}, ${d.invoices} invoices`;
  }
}
