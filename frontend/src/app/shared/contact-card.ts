import { Component, input } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';

export interface ContactInfo {
  contactName?: string | null;
  email?: string | null;
  phone?: string | null;
  city?: string | null;
  country?: string | null;
  vatNumber?: string | null;
}

/** Contact details of a customer or supplier. Empty fields are left out. */
@Component({
  selector: 'app-contact-card',
  imports: [MatCardModule, MatIconModule],
  template: `
    <mat-card appearance="outlined">
      <mat-card-header><mat-card-title>Contact</mat-card-title></mat-card-header>
      <mat-card-content>
        <ul>
          @if (contact().contactName; as name) {
            <li><mat-icon>person</mat-icon>{{ name }}</li>
          }
          @if (contact().email; as email) {
            <li><mat-icon>mail</mat-icon><a class="inline-link" [href]="'mailto:' + email">{{ email }}</a></li>
          }
          @if (contact().phone; as phone) {
            <li><mat-icon>call</mat-icon>{{ phone }}</li>
          }
          <li><mat-icon>location_on</mat-icon>{{ place() }}</li>
          @if (contact().vatNumber; as vat) {
            <li><mat-icon>badge</mat-icon>VAT {{ vat }}</li>
          }
        </ul>
      </mat-card-content>
    </mat-card>
  `,
  styles: `
    :host { display: block; }
    mat-card { height: 100%; }
    ul { list-style: none; margin: 8px 0 0; padding: 0; display: grid; gap: 8px; }
    li { display: flex; align-items: center; gap: 10px; }
    mat-icon { color: var(--mat-sys-on-surface-variant); font-size: 20px; width: 20px; height: 20px; }
  `,
})
export class ContactCard {
  readonly contact = input.required<ContactInfo>();

  protected place(): string {
    return [this.contact().city, this.contact().country].filter(Boolean).join(', ');
  }
}
