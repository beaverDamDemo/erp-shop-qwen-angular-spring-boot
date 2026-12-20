import type { ColDef } from 'ag-grid-community';
import type { MovementType, StockMovement } from '../../core/api/documents';
import { dateTimeColumn, linkColumn, numberColumn } from '../../shared/grid';

export const MOVEMENT_LABELS: Record<MovementType, string> = {
  DELIVERY: 'Delivery',
  SALE: 'Sale',
  ASSEMBLY_IN: 'Assembled PC',
  ASSEMBLY_OUT: 'Used in assembly',
};

/** Where a movement's reference points: the invoice, the delivery, or the assembled pre-built PC. */
function referenceLink(m: StockMovement): unknown[] {
  switch (m.referenceType) {
    case 'SALES_INVOICE':
      return ['/invoices', m.referenceId];
    case 'SUPPLIER_DELIVERY':
      return ['/deliveries', m.referenceId];
    case 'ASSEMBLY':
      return ['/products', m.referenceId];
    default:
      return [];
  }
}

/**
 * Columns for stock movement grids. Call in an injection context (links inject the Router).
 * Leave out the product columns when the grid already belongs to one product.
 */
export function stockMovementColumns(withProduct: boolean): ColDef<StockMovement>[] {
  const product: ColDef<StockMovement>[] = withProduct
    ? [
        { field: 'sku', headerName: 'SKU', width: 175 },
        {
          field: 'productName',
          headerName: 'Product',
          flex: 2,
          minWidth: 260,
          ...linkColumn<StockMovement>((m) => ['/products', m.productId]),
        },
      ]
    : [];
  return [
    { field: 'movedAt', headerName: 'Date', width: 175, ...dateTimeColumn, sort: 'desc' },
    ...product,
    {
      field: 'movementType',
      headerName: 'Type',
      width: 160,
      valueFormatter: (p) => MOVEMENT_LABELS[p.value as MovementType] ?? p.value,
      filterParams: { valueFormatter: (p: { value: MovementType }) => MOVEMENT_LABELS[p.value] ?? p.value },
    },
    {
      field: 'quantity',
      headerName: 'Change',
      width: 105,
      ...numberColumn,
      valueFormatter: (p) => (p.value > 0 ? `+${p.value}` : String(p.value)),
      cellClassRules: { 'qty-in': (p) => p.value > 0, 'qty-out': (p) => p.value < 0 },
    },
    { field: 'stockAfter', headerName: 'Stock after', width: 120, ...numberColumn },
    {
      field: 'referenceLabel',
      headerName: 'Reference',
      flex: 1,
      minWidth: 200,
      ...linkColumn<StockMovement>(referenceLink),
    },
  ];
}
