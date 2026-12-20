import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatTooltipModule } from '@angular/material/tooltip';
import type { Category } from '../../core/api/products';
import { problemMessage } from '../../shared/problem';

export interface NewProductData {
  categories: Category[];
  /** The delivery's supplier, stored as the product's default supplier. */
  supplierId: number | null;
  /** What the user typed in the product search, as a starting name. */
  name: string;
}

export interface CreatedProduct {
  id: number;
  sku: string;
  name: string;
}

interface AttributeRow {
  key: string;
  value: string;
}

/** Quick-create for a product the shop has never stocked. It starts with no stock; the delivery adds it. */
@Component({
  selector: 'app-new-product-dialog',
  imports: [
    FormsModule,
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
    MatTooltipModule,
  ],
  template: `
    <h2 mat-dialog-title>New product</h2>
    <mat-dialog-content>
      <p class="hint">For an item the shop has never stocked. The SKU is assigned automatically.</p>
      <div class="row">
        <mat-form-field appearance="outline" class="grow">
          <mat-label>Category</mat-label>
          <mat-select [(ngModel)]="categoryId" required>
            @for (c of categories; track c.id) {
              <mat-option [value]="c.id">{{ c.name }}</mat-option>
            }
          </mat-select>
        </mat-form-field>
        <mat-form-field appearance="outline" class="grow">
          <mat-label>Brand</mat-label>
          <input matInput [(ngModel)]="brand" required maxlength="100" />
        </mat-form-field>
      </div>
      <mat-form-field appearance="outline" class="full">
        <mat-label>Name</mat-label>
        <input matInput [(ngModel)]="name" required maxlength="200" placeholder="e.g. Arctic P14 PWM Case Fan (140 mm x 25 mm, 12V)" />
      </mat-form-field>
      <div class="row">
        <mat-form-field appearance="outline" class="grow">
          <mat-label>Retail price</mat-label>
          <span matTextPrefix>€&nbsp;</span>
          <input matInput type="number" min="0" step="0.01" [(ngModel)]="price" required />
          <mat-hint>incl. VAT, what customers pay</mat-hint>
        </mat-form-field>
        <mat-form-field appearance="outline" class="grow">
          <mat-label>Reorder level</mat-label>
          <input matInput type="number" min="0" step="1" [(ngModel)]="reorderLevel" />
          <mat-hint>warn when stock falls to this</mat-hint>
        </mat-form-field>
      </div>
      <mat-form-field appearance="outline" class="full">
        <mat-label>Description (optional)</mat-label>
        <textarea matInput rows="2" [(ngModel)]="description"></textarea>
      </mat-form-field>

      <div class="attr-head">
        <span>Specifications <span class="hint">(optional, e.g. color = white, size_mm = 140)</span></span>
        <button mat-button type="button" (click)="addAttribute()"><mat-icon>add</mat-icon>Add</button>
      </div>
      @for (a of attributes(); track $index; let i = $index) {
        <div class="row attr">
          <mat-form-field appearance="outline" subscriptSizing="dynamic" class="grow">
            <mat-label>Name</mat-label>
            <input matInput [ngModel]="a.key" (ngModelChange)="setAttribute(i, { key: $event })" />
          </mat-form-field>
          <mat-form-field appearance="outline" subscriptSizing="dynamic" class="grow">
            <mat-label>Value</mat-label>
            <input matInput [ngModel]="a.value" (ngModelChange)="setAttribute(i, { value: $event })" />
          </mat-form-field>
          <button mat-icon-button type="button" matTooltip="Remove" (click)="removeAttribute(i)">
            <mat-icon>close</mat-icon>
          </button>
        </div>
      }

      @if (error()) {
        <p class="error">{{ error() }}</p>
      }
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button mat-dialog-close type="button">Cancel</button>
      <button mat-flat-button type="button" [disabled]="!valid() || saving()" (click)="save()">
        Create and add to delivery
      </button>
    </mat-dialog-actions>
  `,
  styles: `
    mat-dialog-content { width: 620px; max-width: 100%; }
    .hint { color: var(--mat-sys-on-surface-variant); font: var(--mat-sys-body-small); margin-top: 0; }
    .row { display: flex; gap: 12px; align-items: center; }
    .grow { flex: 1; }
    .full { width: 100%; }
    .attr { margin-bottom: 8px; }
    .attr-head { display: flex; align-items: center; justify-content: space-between; margin: 4px 0 8px; }
    .error { color: var(--mat-sys-error); }
  `,
})
export class NewProductDialog {
  private readonly http = inject(HttpClient);
  private readonly ref = inject(MatDialogRef<NewProductDialog, CreatedProduct>);
  private readonly data = inject<NewProductData>(MAT_DIALOG_DATA);

  protected readonly categories = this.data.categories.filter((c) => c.code !== 'PREBUILT');

  // Form state; [(ngModel)] binds straight to these signals.
  protected readonly categoryId = signal<number | null>(null);
  protected readonly brand = signal('');
  protected readonly name = signal(this.data.name);
  protected readonly price = signal<number | null>(null);
  protected readonly reorderLevel = signal(1);
  protected readonly description = signal('');
  protected readonly attributes = signal<AttributeRow[]>([]);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly valid = computed(
    () =>
      this.categoryId() != null &&
      this.brand().trim() !== '' &&
      this.name().trim() !== '' &&
      this.price() != null &&
      this.price()! >= 0,
  );

  protected addAttribute(): void {
    this.attributes.update((rows) => [...rows, { key: '', value: '' }]);
  }

  protected setAttribute(index: number, patch: Partial<AttributeRow>): void {
    this.attributes.update((rows) => rows.map((r, i) => (i === index ? { ...r, ...patch } : r)));
  }

  protected removeAttribute(index: number): void {
    this.attributes.update((rows) => rows.filter((_, i) => i !== index));
  }

  protected save(): void {
    const attributes: Record<string, string | number | boolean> = {};
    for (const { key, value } of this.attributes()) {
      const v = value.trim();
      if (!key.trim() || !v) continue;
      // Numbers and yes/no stay typed, so they read like the seeded specs ("120 mm", "Yes").
      attributes[key.trim()] =
        /^-?\d+(\.\d+)?$/.test(v) ? Number(v) : /^(true|yes)$/i.test(v) ? true : /^(false|no)$/i.test(v) ? false : v;
    }
    this.saving.set(true);
    this.error.set(null);
    this.http
      .post<CreatedProduct>('/api/products', {
        categoryId: this.categoryId(),
        brand: this.brand(),
        name: this.name(),
        price: this.price(),
        reorderLevel: this.reorderLevel(),
        description: this.description(),
        defaultSupplierId: this.data.supplierId,
        attributes,
      })
      .subscribe({
        next: (created) => this.ref.close(created),
        error: (e: HttpErrorResponse) => {
          this.saving.set(false);
          this.error.set(problemMessage(e, 'The product could not be created.'));
        },
      });
  }
}
