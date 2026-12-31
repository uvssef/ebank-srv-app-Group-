import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, provideRouter, Router, RouterStateSnapshot } from '@angular/router';
import { AuthService, Role } from '../services/auth-service';
import { authGuard } from './auth-guard';

describe('authGuard', () => {
  const login = vi.fn(async () => {});
  const run = (authenticated: boolean, userRole: Role, required?: Role) => {
    login.mockClear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: { isAuthenticated: () => authenticated, hasRole: (r: Role) => r === userRole, login },
        },
      ],
    });
    return TestBed.runInInjectionContext(() =>
      authGuard(required)({} as ActivatedRouteSnapshot, { url: '/conseiller' } as RouterStateSnapshot),
    );
  };

  it('envoie vers la connexion si non connecte', async () => {
    expect(await run(false, 'CLIENT', 'CONSEILLER')).toBe(false);
    expect(login).toHaveBeenCalledWith('/conseiller');
  });

  it("refuse un client dans l'espace conseiller", async () => {
    const result = await run(true, 'CLIENT', 'CONSEILLER');
    expect(result).toEqual(TestBed.inject(Router).parseUrl('/acces-refuse'));
  });

  it('accepte le bon role', async () => {
    expect(await run(true, 'CONSEILLER', 'CONSEILLER')).toBe(true);
  });
});
