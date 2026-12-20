/** Types returned by the customers and suppliers APIs. */

export type CustomerType = 'BUSINESS' | 'INDIVIDUAL';

export interface CustomerSummary {
  id: number;
  customerNumber: string;
  customerType: CustomerType;
  name: string;
  contactName: string | null;
  email: string | null;
  phone: string | null;
  city: string | null;
  country: string;
  vatNumber: string | null;
  createdAt: string;
  invoiceCount: number;
  totalGross: number;
  openGross: number;
  lastInvoiceDate: string | null;
}

export interface CustomerInvoice {
  id: number;
  invoiceNumber: string;
  invoiceDate: string;
  status: 'OPEN' | 'PAID';
  paymentMethod: 'CARD' | 'CASH' | 'BANK_TRANSFER';
  lineCount: number;
  units: number;
  totalNet: number;
  totalGross: number;
}

export interface CustomerProduct {
  productId: number;
  sku: string;
  name: string;
  categoryName: string;
  quantity: number;
  totalGross: number;
  lastBought: string;
  invoiceCount: number;
}

export interface SupplierSummary {
  id: number;
  name: string;
  contactName: string | null;
  email: string | null;
  phone: string | null;
  city: string | null;
  country: string;
  createdAt: string;
  deliveryCount: number;
  totalCost: number;
  lastDeliveryDate: string | null;
  defaultForProducts: number;
}

export interface SupplierDelivery {
  id: number;
  deliveryNumber: string;
  deliveryDate: string;
  supplierReference: string | null;
  receivedBy: string;
  lineCount: number;
  units: number;
  totalCost: number;
}

export interface SupplierProduct {
  productId: number;
  sku: string;
  name: string;
  categoryName: string;
  unitsDelivered: number;
  lastUnitCost: number;
  lastDelivered: string;
  stockOnHand: number;
  defaultSupplier: boolean;
}
