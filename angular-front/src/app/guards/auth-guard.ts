import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService, Role } from '../services/auth-service';

// Sans role : il suffit d'etre connecte. Avec un role : il faut aussi avoir ce role.
// Ce guard sert au confort d'utilisation ; la vraie protection est dans la Gateway.
export const authGuard = (role?: Role): CanActivateFn => {
  return async (route, state) => {
    const authService = inject(AuthService);
    const router = inject(Router);
    if (!authService.isAuthenticated()) {
      await authService.login(state.url);
      return false;
    }
    if (role && !authService.hasRole(role)) {
      return router.parseUrl('/acces-refuse');
    }
    return true;
  };
};
