/** Types returned by the invoices, deliveries and stock movements APIs. */

export interface InvoiceSummary {
  id: number;
  invoiceNumber: string;
  invoiceDate: string;
  customerId: number;
  customerNumber: string;
  customerName: string;
  customerType: 'BUSINESS' | 'INDIVIDUAL';
  status: 'OPEN' | 'PAID';
  paymentMethod: 'CARD' | 'CASH' | 'BANK_TRANSFER';
  lineCount: number;
  units: number;
  totalNet: number;
  totalVat: number;
  totalGross: number;
  createdBy: string;
  createdAt: string;
}

export interface InvoiceLine {
  lineNo: number;
  productId: number;
  sku: string;
  productName: string;
  quantity: number;
  unitPrice: number;
  discountPct: number;
  lineTotal: number;
}

export interface InvoiceDetail {
  invoice: InvoiceSummary;
  lines: InvoiceLine[];
}

export interface DeliverySummary {
  id: number;
  deliveryNumber: string;
  deliveryDate: string;
  supplierId: number;
  supplierName: string;
  supplierReference: string | null;
  receivedBy: string;
  lineCount: number;
  units: number;
  totalCost: number;
  createdAt: string;
}

export interface DeliveryLine {
  lineNo: number;
  productId: number;
  sku: string;
  productName: string;
  categoryName: string;
  quantity: number;
  unitCost: number;
  lineCost: number;
}

export interface DeliveryDetail {
  delivery: DeliverySummary;
  lines: DeliveryLine[];
}

export type MovementType = 'DELIVERY' | 'SALE' | 'ASSEMBLY_IN' | 'ASSEMBLY_OUT';

export interface StockMovement {
  id: number;
  movedAt: string;
  productId: number;
  sku: string;
  productName: string;
  movementType: MovementType;
  quantity: number;
  stockAfter: number;
  referenceType: 'SALES_INVOICE' | 'SUPPLIER_DELIVERY' | 'ASSEMBLY' | null;
  referenceId: number | null;
  referenceLabel: string | null;
  note: string | null;
}
