import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatCardModule } from '@angular/material/card';
import { ActivatedRoute } from '@angular/router';
import { map } from 'rxjs';

/** Stand-in for a screen that is not built yet. Each route replaces it with the real page. */
@Component({
  selector: 'app-placeholder',
  imports: [MatCardModule],
  template: `
    <h1>{{ title() }}</h1>
    <mat-card appearance="outlined"><mat-card-content>This screen is not built yet.</mat-card-content></mat-card>
  `,
  styles: `h1 { font: var(--mat-sys-headline-small); margin: 0 0 16px; }`,
})
export class Placeholder {
  protected readonly title = toSignal(inject(ActivatedRoute).data.pipe(map((d) => d['title'] as string)));
}
