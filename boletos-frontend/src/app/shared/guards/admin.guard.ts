import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '\.\./services/auth.service';

export const adminGuard: CanActivateFn = () => {
  const authService = inject(AuthService);
  const router = inject(Router);
  return authService.isAuthenticated() && authService.isAdmin()
    ? true
    : router.parseUrl('/login');
};

export const venueManagementGuard: CanActivateFn = () => {
  const authService = inject(AuthService);
  const router = inject(Router);
  return authService.isAuthenticated() && authService.canManageStadiums()
    ? true
    : router.parseUrl('/login');
};

export const organizerGuard: CanActivateFn = () => {
  const authService = inject(AuthService);
  const router = inject(Router);
  return authService.isAuthenticated() && (authService.isAdmin() || authService.isOrganizer())
    ? true
    : router.parseUrl('/login');
};

export const scannerGuard: CanActivateFn = () => {
  const authService = inject(AuthService);
  const router = inject(Router);
  return authService.isAuthenticated() && (authService.isAdmin() || authService.getRole() === 'CONTROL_ACCESO')
    ? true
    : router.parseUrl('/login');
};
