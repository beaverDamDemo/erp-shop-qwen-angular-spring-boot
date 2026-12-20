import { Signal, effect, inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';

/**
 * Keeps a list page's filters in the URL (replacing the history entry), so a filtered list can be
 * linked to and survives a reload. Call in a component's injection context.
 */
export function syncQueryParams(params: Signal<Record<string, string | null>>): void {
  const router = inject(Router);
  const route = inject(ActivatedRoute);
  effect(() => {
    router.navigate([], { relativeTo: route, queryParams: params(), replaceUrl: true });
  });
}

/** Reads a query parameter, accepting only the given values. */
export function queryParam<T extends string>(name: string, allowed: readonly T[], fallback: T): T {
  const value = inject(ActivatedRoute).snapshot.queryParamMap.get(name);
  return allowed.includes(value as T) ? (value as T) : fallback;
}

export const PERIODS = ['all', 'today', '7d', '30d', '12m'] as const;
export type Period = (typeof PERIODS)[number];

export const PERIOD_LABELS: Record<Period, string> = {
  all: 'All time',
  today: 'Today',
  '7d': 'Last 7 days',
  '30d': 'Last 30 days',
  '12m': 'Last 12 months',
};

/** First day (yyyy-mm-dd, local time) included in the period, or null for all time. */
export function periodStart(period: Period): string | null {
  if (period === 'all') return null;
  const d = new Date();
  if (period === '7d') d.setDate(d.getDate() - 6);
  if (period === '30d') d.setDate(d.getDate() - 29);
  if (period === '12m') d.setFullYear(d.getFullYear() - 1);
  return toIsoDate(d);
}

export function toIsoDate(d: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}
