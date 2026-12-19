import { TitleCasePipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { MatSidenavModule } from '@angular/material/sidenav';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatTooltipModule } from '@angular/material/tooltip';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth/auth.service';

interface NavItem {
  path: string;
  label: string;
  icon: string;
}

/** The logged-in app frame: top bar, side navigation, page content. */
@Component({
  selector: 'app-shell',
  imports: [
    RouterOutlet,
    TitleCasePipe,
    RouterLink,
    RouterLinkActive,
    MatButtonModule,
    MatIconModule,
    MatListModule,
    MatSidenavModule,
    MatToolbarModule,
    MatTooltipModule,
  ],
  template: `
    <mat-toolbar class="topbar">
      <mat-icon class="logo">memory</mat-icon>
      <span class="brand">Mythic Chipworks</span>
      <span class="spacer"></span>
      <span class="user">{{ auth.user()?.displayName }} · {{ auth.user()?.role | titlecase }}</span>
      <button mat-icon-button matTooltip="Sign out" (click)="auth.logout()">
        <mat-icon>logout</mat-icon>
      </button>
    </mat-toolbar>

    <mat-sidenav-container class="container">
      <mat-sidenav mode="side" opened class="sidenav">
        <mat-nav-list>
          @for (item of nav; track item.path) {
            <a mat-list-item [routerLink]="item.path" routerLinkActive #rla="routerLinkActive"
               [routerLinkActiveOptions]="{ exact: item.path === '/' }" [activated]="rla.isActive">
              <mat-icon matListItemIcon>{{ item.icon }}</mat-icon>
              <span matListItemTitle>{{ item.label }}</span>
            </a>
          }
        </mat-nav-list>
      </mat-sidenav>
      <mat-sidenav-content class="content">
        <router-outlet />
      </mat-sidenav-content>
    </mat-sidenav-container>
  `,
  styles: `
    :host { display: flex; flex-direction: column; height: 100vh; }
    .topbar { background: var(--mat-sys-primary); color: var(--mat-sys-on-primary); gap: 8px; }
    .brand { font: var(--mat-sys-title-large); }
    .spacer { flex: 1; }
    .user { font: var(--mat-sys-body-medium); opacity: 0.9; }
    .container { flex: 1; }
    .sidenav { width: 230px; border-right: 1px solid var(--mat-sys-outline-variant); }
    .content { padding: 24px; }
  `,
})
export class Shell {
  protected readonly auth = inject(AuthService);

  protected readonly nav: NavItem[] = [
    { path: '/', label: 'Overview', icon: 'dashboard' },
    { path: '/products', label: 'Products', icon: 'inventory_2' },
    { path: '/customers', label: 'Customers', icon: 'groups' },
    { path: '/suppliers', label: 'Suppliers', icon: 'local_shipping' },
    { path: '/invoices', label: 'Sales invoices', icon: 'receipt_long' },
    { path: '/deliveries', label: 'Supplier deliveries', icon: 'move_to_inbox' },
    { path: '/stock-movements', label: 'Stock movements', icon: 'swap_vert' },
  ];
}
