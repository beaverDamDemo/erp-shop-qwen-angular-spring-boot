import { inject } from '@angular/core';
import { Router } from '@angular/router';
import {
  AllCommunityModule,
  type ColDef,
  type ICellRendererParams,
  ModuleRegistry,
  type ValueFormatterParams,
  themeQuartz,
} from 'ag-grid-community';
import { formatCode, formatDate, formatDateTime, formatEur } from './format';

// AG Grid Community: every free feature. Registered here rather than in main.ts, so the grid library is only
// downloaded with the first page that shows a table (every grid page imports this file) and not at startup.
ModuleRegistry.registerModules([AllCommunityModule]);

/** AG Grid theme matched to the Angular Material colours and font. */
export const gridTheme = themeQuartz.withParams({
  fontFamily: 'Roboto, sans-serif',
  fontSize: 14,
  accentColor: 'var(--mat-sys-primary)',
  headerBackgroundColor: 'var(--mat-sys-surface-container)',
  headerFontWeight: 500,
  borderColor: 'var(--mat-sys-outline-variant)',
  wrapperBorderRadius: 8,
  browserColorScheme: 'light',
});

/**
 * Column settings to spread into a typed ColDef. Only row-independent properties, so spreading
 * keeps the row type of `field` and friends.
 */
export type ColumnPreset = Pick<
  ColDef,
  'type' | 'filter' | 'filterParams' | 'valueFormatter' | 'cellRenderer' | 'cellRendererParams'
>;

export const eurColumn: ColumnPreset = {
  type: 'rightAligned',
  filter: 'agNumberColumnFilter',
  valueFormatter: (p: ValueFormatterParams) => formatEur(p.value),
};

export const numberColumn: ColumnPreset = {
  type: 'rightAligned',
  filter: 'agNumberColumnFilter',
};

export const dateColumn: ColumnPreset = {
  filter: 'agDateColumnFilter',
  valueFormatter: (p: ValueFormatterParams) => formatDate(p.value),
  filterParams: {
    // Dates arrive as yyyy-mm-dd strings.
    comparator: (filterDate: Date, cell: string) => {
      const cellTime = new Date(`${cell}T00:00:00`).getTime();
      return cellTime === filterDate.getTime() ? 0 : cellTime < filterDate.getTime() ? -1 : 1;
    },
  },
};

/** Timestamp column (ISO instant); filters by the local calendar day. */
export const dateTimeColumn: ColumnPreset = {
  filter: 'agDateColumnFilter',
  valueFormatter: (p: ValueFormatterParams) => formatDateTime(p.value),
  filterParams: {
    comparator: (filterDate: Date, cell: string) => {
      const d = new Date(cell);
      const day = new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime();
      return day === filterDate.getTime() ? 0 : day < filterDate.getTime() ? -1 : 1;
    },
  },
};

/**
 * Column whose cells are in-app links: linkColumn(row => ['/products', row.id]).
 * Call it in a component field initializer (it injects the Router). The cell is a real <a href>,
 * so ctrl/middle-click opens a new tab; a plain click navigates inside the app.
 */
export function linkColumn<T>(link: (row: T) => unknown[]): ColumnPreset {
  const router = inject(Router);
  return {
    cellRenderer: (params: ICellRendererParams<T>) => {
      if (!params.data) return '';
      const url = router.serializeUrl(router.createUrlTree(link(params.data)));
      const a = document.createElement('a');
      a.className = 'grid-link';
      a.href = url;
      a.textContent = params.valueFormatted ?? params.value ?? '';
      a.addEventListener('click', (event) => {
        event.stopPropagation();
        if (event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey) return;
        event.preventDefault();
        router.navigateByUrl(url);
      });
      return a;
    },
  };
}

/** Column for enum codes such as OPEN or BANK_TRANSFER, shown as "Open", "Bank transfer". */
export const codeColumn: ColumnPreset = {
  valueFormatter: (p: ValueFormatterParams) => formatCode(p.value),
  filterParams: { valueFormatter: (p: ValueFormatterParams) => formatCode(p.value) },
};

/**
 * Column defaults for every grid: sortable, filterable, resizable. The filter icon stays out of
 * the header (it costs too much width); filters open from the column menu on hover.
 */
export const listColDef: ColDef = {
  sortable: true,
  filter: true,
  resizable: true,
  suppressHeaderFilterButton: true,
};

/** Same for the grids inside detail-page tabs, whose columns share the width. */
export const tabColDef: ColDef = { ...listColDef, flex: 1 };
