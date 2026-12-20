/** Display formatting shared by grids and pages: English text, EUR amounts. */

const eur = new Intl.NumberFormat('en-IE', { style: 'currency', currency: 'EUR' });
const day = new Intl.DateTimeFormat('en-GB', { day: '2-digit', month: 'short', year: 'numeric' });

export function formatEur(value: number | null | undefined): string {
  return value == null ? '' : eur.format(value);
}

/** Formats an ISO date (yyyy-mm-dd) or timestamp as "26 Nov 2026". */
export function formatDate(value: string | null | undefined): string {
  if (!value) return '';
  const date = value.length === 10 ? new Date(`${value}T00:00:00`) : new Date(value);
  return day.format(date);
}

/** Unit suffixes used in attribute keys, e.g. size_mm, voltage_v, capacity_gb. */
const UNITS: Record<string, string> = {
  mm: 'mm',
  cm: 'cm',
  m: 'm',
  inch: '″',
  v: 'V',
  w: 'W',
  a: 'A',
  gb: 'GB',
  tb: 'TB',
  mb: 'MB',
  mhz: 'MHz',
  ghz: 'GHz',
  hz: 'Hz',
  rpm: 'rpm',
  ms: 'ms',
  db: 'dB',
  dba: 'dBA',
  g: 'g',
  kg: 'kg',
  mbps: 'MB/s',
  mts: 'MT/s',
  pct: '%',
};

const ACRONYMS = new Set(['rgb', 'cpu', 'gpu', 'psu', 'ram', 'ssd', 'hdd', 'usb', 'tdp', 'vram', 'pcie', 'nvme', 'tbw', 'ddr', 'atx', 'oled', 'ips', 'va', 'tn', 'hdr', 'id', 'rpm', 'dpi', 'fps', 'mts']);

export interface AttributeView {
  label: string;
  value: string;
}

/** Turns {"size_mm":120,"voltage_v":12,"rgb":false} into readable label/value pairs. */
export function describeAttributes(attributes: Record<string, unknown>): AttributeView[] {
  return Object.entries(attributes).map(([key, raw]) => {
    const parts = key.split('_');
    const last = parts[parts.length - 1];
    // "max_rpm" stays "Max RPM" rather than shrinking to "Max".
    const unit = parts.length > 1 && !(parts.length === 2 && parts[0] === 'max') ? UNITS[last] : undefined;
    const words = unit ? parts.slice(0, -1) : parts;
    const label = words
      .map((w, i) => (ACRONYMS.has(w) ? w.toUpperCase() : i === 0 ? w.charAt(0).toUpperCase() + w.slice(1) : w))
      .join(' ');
    let value: string;
    if (typeof raw === 'boolean') value = raw ? 'Yes' : 'No';
    else if (raw == null) value = '–';
    else value = unit ? `${raw} ${unit}`.replace(' ″', '″') : String(raw);
    return { label, value };
  });
}

/**
 * One-line spec summary for grids: values with units stand alone ("120 mm"), true flags show
 * their label ("RGB"), false flags are left out, other numbers get their label ("Max RPM 1800").
 */
export function summarizeAttributes(attributes: Record<string, unknown>): string {
  const keys = Object.keys(attributes);
  return describeAttributes(attributes)
    .map((a, i) => {
      const raw = attributes[keys[i]];
      if (typeof raw === 'boolean') return raw ? a.label : null;
      if (typeof raw === 'number' && a.value === String(raw)) return `${a.label} ${a.value}`;
      return a.value;
    })
    .filter((v): v is string => !!v && v !== '–')
    .join(' · ');
}

/** BANK_TRANSFER -> "Bank transfer", OPEN -> "Open". */
export function formatCode(value: string | null | undefined): string {
  if (!value) return '';
  const text = value.toLowerCase().replace(/_/g, ' ');
  return text.charAt(0).toUpperCase() + text.slice(1);
}

const dateTime = new Intl.DateTimeFormat('en-GB', {
  day: '2-digit',
  month: 'short',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
});

/** Formats a timestamp as "26 Nov 2026, 07:48" in local time. */
export function formatDateTime(value: string | null | undefined): string {
  return value ? dateTime.format(new Date(value)) : '';
}
