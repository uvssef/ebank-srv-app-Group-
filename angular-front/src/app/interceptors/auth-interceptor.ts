import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { GATEWAY_URL } from '../app.settings';
import { AuthService } from '../services/auth-service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  // le token n'est envoye qu'a notre Gateway, jamais a un autre site
  if (!req.url.startsWith(GATEWAY_URL + '/') || !authService.isAuthenticated()) {
    return next(req);
  }
  return from(authService.getToken()).pipe(
    switchMap((token) =>
      next(token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req),
    ),
  );
};
