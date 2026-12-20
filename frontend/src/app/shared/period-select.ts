import { Component, model } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { PERIOD_LABELS, PERIODS, type Period } from './list-state';

/** Date period picker for list pages: all time, today, last 7 / 30 days, last 12 months. */
@Component({
  selector: 'app-period-select',
  imports: [FormsModule, MatFormFieldModule, MatSelectModule],
  template: `
    <mat-form-field appearance="outline" subscriptSizing="dynamic">
      <mat-label>Period</mat-label>
      <mat-select [ngModel]="period()" (ngModelChange)="period.set($event)">
        @for (p of periods; track p) {
          <mat-option [value]="p">{{ labels[p] }}</mat-option>
        }
      </mat-select>
    </mat-form-field>
  `,
  styles: `mat-form-field { width: 180px; }`,
})
export class PeriodSelect {
  readonly period = model.required<Period>();
  protected readonly periods = PERIODS;
  protected readonly labels = PERIOD_LABELS;
}
