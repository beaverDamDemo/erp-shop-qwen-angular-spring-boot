import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { type ColDef, type ICellRendererParams, type ValueFormatterParams, themeQuartz } from 'ag-grid-community';
import { formatDate, formatEur } from './format';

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
