import { Injectable, inject } from '@angular/core';
import { type ActivatedRouteSnapshot, BaseRouteReuseStrategy, Router } from '@angular/router';
import type { Navigation } from '../../core/api/assistant';

/** Set while the assistant opens a page; read by the route reuse strategy. */
@Injectable({ providedIn: 'root' })
export class ReloadFlag {
  reload = false;
}

/**
 * Angular reuses a page when only its query parameters change, and the list pages read their
 * filters from the URL once, when they are created. So when the assistant opens the page that
 * is already showing, with other filters, the page must be created again: during such a
 * navigation the innermost route is not reused. Every other navigation behaves as before.
 */
@Injectable()
export class AssistantRouteReuseStrategy extends BaseRouteReuseStrategy {
  private readonly flag = inject(ReloadFlag);

  override shouldReuseRoute(future: ActivatedRouteSnapshot, curr: ActivatedRouteSnapshot): boolean {
    const reuse = super.shouldReuseRoute(future, curr);
    return reuse && !(this.flag.reload && !future.firstChild);
  }
}

/** Opens a page the assistant chose, with its filters, even if that page is already open. */
@Injectable({ providedIn: 'root' })
export class PageOpener {
  private readonly router = inject(Router);
  private readonly flag = inject(ReloadFlag);

  open(navigation: Navigation): void {
    this.flag.reload = true;
    this.router
      .navigate([navigation.path], { queryParams: navigation.queryParams })
      .finally(() => (this.flag.reload = false));
  }
}
