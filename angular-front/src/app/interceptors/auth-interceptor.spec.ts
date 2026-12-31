import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '../services/auth-service';
import { authInterceptor } from './auth-interceptor';

describe('authInterceptor', () => {
  const setup = (authenticated: boolean) => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        {
          provide: AuthService,
          useValue: { isAuthenticated: () => authenticated, getToken: async () => 'jeton' },
        },
      ],
    });
    return { http: TestBed.inject(HttpClient), backend: TestBed.inject(HttpTestingController) };
  };

  it('ajoute le token aux requetes de la Gateway', async () => {
    const { http, backend } = setup(true);
    http.get('http://localhost:9999/credit-service/credits').subscribe();
    await Promise.resolve();
    await Promise.resolve();
    const { request } = backend.expectOne('http://localhost:9999/credit-service/credits');
    expect(request.headers.get('Authorization')).toBe('Bearer jeton');
  });

  it("n'envoie jamais le token a un autre site", () => {
    const { http, backend } = setup(true);
    http.get('http://localhost:9999.exemple.com/x').subscribe();
    const { request } = backend.expectOne('http://localhost:9999.exemple.com/x');
    expect(request.headers.has('Authorization')).toBe(false);
  });

  it("n'ajoute rien si l'utilisateur n'est pas connecte", () => {
    const { http, backend } = setup(false);
    http.get('http://localhost:9999/x').subscribe();
    expect(backend.expectOne('http://localhost:9999/x').request.headers.has('Authorization')).toBe(false);
  });
});
