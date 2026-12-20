import type { HttpErrorResponse } from '@angular/common/http';

/** The readable message from a backend error (RFC 9457 problem detail), or a fallback. */
export function problemMessage(error: HttpErrorResponse, fallback: string): string {
  if (error.status === 0) return 'The server cannot be reached. Is the backend running?';
  const detail = (error.error as { detail?: unknown } | null)?.detail;
  return typeof detail === 'string' && detail ? detail : fallback;
}
