import { Component, OnInit, inject } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { defaultRouteForRole } from '../../core/util/role-routing.util';

@Component({
  selector: 'app-dashboard-redirect',
  standalone: true,
  template: '',
})
export class DashboardRedirectComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  ngOnInit(): void {
    const role = this.auth.activeMode() ?? this.auth.currentUser()?.role ?? 'CLIENTE';
    this.router.navigateByUrl(defaultRouteForRole(role), { replaceUrl: true });
  }
}
