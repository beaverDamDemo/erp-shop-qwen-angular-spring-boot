import { Component, input } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';

/**
 * One key figure on a detail page: label, big value, small note.
 * The value can also be projected as content (e.g. a link) instead of the `value` input.
 */
@Component({
  selector: 'app-stat-card',
  imports: [MatCardModule, MatIconModule],
  template: `
    <mat-card appearance="outlined" [class.warn]="warn()">
      <mat-card-content>
        <div class="label">{{ label() }}</div>
        <div class="value" [class.small]="small()">
          @if (value() != null) {
            {{ value() }}
          }
          <ng-content />
          @if (warn()) {
            <mat-icon class="warn-icon">warning</mat-icon>
          }
        </div>
        @if (note()) {
          <div class="note">{{ note() }}</div>
        }
      </mat-card-content>
    </mat-card>
  `,
  styles: `
    :host { display: block; }
    mat-card { height: 100%; }
    .label { color: var(--mat-sys-on-surface-variant); font: var(--mat-sys-label-large); }
    .value { font: var(--mat-sys-headline-small); margin: 4px 0; display: flex; align-items: center; gap: 6px; }
    .value.small { font: var(--mat-sys-title-medium); }
    .note { color: var(--mat-sys-on-surface-variant); font: var(--mat-sys-body-small); }
    .warn { border-color: var(--mat-sys-error); }
    .warn .value, .warn-icon { color: var(--mat-sys-error); }
  `,
})
export class StatCard {
  readonly label = input.required<string>();
  readonly value = input<string | number | null>(null);
  readonly note = input<string | null>(null);
  readonly warn = input(false);
  /** Smaller value text, for names rather than numbers. */
  readonly small = input(false);
}
