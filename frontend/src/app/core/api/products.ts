/** Types returned by the backend's products API (/api/products, /api/categories). */

export type Attributes = Record<string, string | number | boolean | null>;

export interface Category {
  id: number;
  code: string;
  name: string;
  productCount: number;
}

export interface ProductListItem {
  id: number;
  sku: string;
  name: string;
  brand: string;
  categoryCode: string;
  categoryName: string;
  price: number;
  stockOnHand: number;
  reorderLevel: number;
  lowStock: boolean;
  prebuilt: boolean;
  active: boolean;
  attributes: Attributes;
}

export interface ProductDetail {
  id: number;
  sku: string;
  name: string;
  brand: string;
  categoryCode: string;
  categoryName: string;
  description: string | null;
  price: number;
  stockOnHand: number;
  reorderLevel: number;
  lowStock: boolean;
  prebuilt: boolean;
  active: boolean;
  attributes: Attributes;
  defaultSupplier: { id: number; name: string } | null;
  lastUnitCost: number | null;
  lastDeliveryDate: string | null;
  lastSaleDate: string | null;
  unitsSoldLast12Months: number;
  createdAt: string;
}

export interface ProductDelivery {
  deliveryId: number;
  deliveryNumber: string;
  deliveryDate: string;
  supplierId: number;
  supplierName: string;
  supplierReference: string | null;
  quantity: number;
  unitCost: number;
}

export interface ProductSale {
  invoiceId: number;
  invoiceNumber: string;
  invoiceDate: string;
  customerId: number;
  customerName: string;
  quantity: number;
  unitPrice: number;
  discountPct: number;
  lineTotal: number;
}

export interface BomLink {
  productId: number;
  sku: string;
  name: string;
  categoryCode: string;
  categoryName: string;
  quantity: number;
  price: number;
  stockOnHand: number;
}
