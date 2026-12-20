/** Types of the AI assistant API (/api/assistant). */

export type EntityType = 'product' | 'customer' | 'supplier' | 'invoice' | 'delivery';

export interface EntityRef {
  type: EntityType;
  id: number;
  label: string;
}

/** A record the assistant found; shown as a clickable card. */
export interface ResultItem {
  type: EntityType;
  id: number;
  title: string;
  subtitle: string;
  related: EntityRef[];
}

/** One tool call the model made. */
export interface ToolStep {
  tool: string;
  arguments: Record<string, unknown>;
  sql: string | null;
  rowCount: number;
  error: string | null;
}

/** Rows of a SQL query whose results cannot be linked (totals, rankings). */
export interface TableData {
  columns: string[];
  rows: unknown[][];
}

/** A page the assistant opened: route, list filters (query parameters) and a short description. */
export interface Navigation {
  path: string;
  queryParams: Record<string, string>;
  label: string;
}

export interface AskResponse {
  answer: string;
  results: ResultItem[];
  table: TableData | null;
  navigation: Navigation | null;
  steps: ToolStep[];
  model: string;
  durationMs: number;
}

export interface AssistantStatus {
  model: string;
  reachable: boolean;
  modelAvailable: boolean;
}

export interface Turn {
  role: 'user' | 'assistant';
  content: string;
}

/** The app route of a record. */
export function entityLink(type: EntityType, id: number): string[] {
  const base: Record<EntityType, string> = {
    product: '/products',
    customer: '/customers',
    supplier: '/suppliers',
    invoice: '/invoices',
    delivery: '/deliveries',
  };
  return [base[type], String(id)];
}

export const ENTITY_ICONS: Record<EntityType, string> = {
  product: 'inventory_2',
  customer: 'person',
  supplier: 'local_shipping',
  invoice: 'receipt_long',
  delivery: 'move_to_inbox',
};
