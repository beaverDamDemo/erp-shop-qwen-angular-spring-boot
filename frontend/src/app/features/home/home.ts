import { Component, inject } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { AuthService } from '../../core/auth/auth.service';

/** Overview page. Sales, low-stock and delivery widgets come with the business data. */
@Component({
  selector: 'app-home',
  imports: [MatCardModule],
  template: `
    <h1>Welcome back, {{ auth.user()?.displayName }}</h1>
    <mat-card appearance="outlined">
      <mat-card-content>
        Recent sales, low-stock warnings and recent deliveries will appear here once the shop data is in place.
      </mat-card-content>
    </mat-card>
  `,
  styles: `h1 { font: var(--mat-sys-headline-small); margin: 0 0 16px; }`,
})
export class Home {
  protected readonly auth = inject(AuthService);
}
