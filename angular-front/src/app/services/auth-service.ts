import { Service, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { KEYCLOAK_CONFIG } from '../app.settings';

export type Role = 'CLIENT' | 'CONSEILLER';

@Service()
export class AuthService {
  private keycloak = new Keycloak(KEYCLOAK_CONFIG);
  private authenticated = signal(false);
  private roles = signal<string[]>([]);
  private name = signal('');

  isAuthenticated = this.authenticated.asReadonly();
  username = this.name.asReadonly();

  // appele une fois au demarrage : lit la reponse de Keycloak au retour de la page de connexion
  async init(): Promise<void> {
    try {
      await this.keycloak.init({ pkceMethod: 'S256', checkLoginIframe: false });
    } catch (error) {
      console.error('Connexion Keycloak impossible', error);
    }
    this.refreshState();
  }

  hasRole(role: Role): boolean {
    return this.roles().includes(role);
  }

  // numero du client dans customer-service, ajoute au JWT par Keycloak
  customerId(): number | undefined {
    return this.keycloak.tokenParsed?.['customerId'];
  }

  login(returnUrl = '/'): Promise<void> {
    return this.keycloak.login({ redirectUri: window.location.origin + returnUrl });
  }

  logout(): Promise<void> {
    return this.keycloak.logout({ redirectUri: window.location.origin + '/' });
  }

  // le token dure 5 minutes : on le renouvelle s'il expire dans moins de 30 secondes
  async getToken(): Promise<string | undefined> {
    try {
      await this.keycloak.updateToken(30);
    } catch {
      this.keycloak.clearToken();
      this.refreshState();
    }
    return this.keycloak.token;
  }

  private refreshState(): void {
    this.authenticated.set(this.keycloak.authenticated ?? false);
    this.roles.set(this.keycloak.tokenParsed?.realm_access?.roles ?? []);
    this.name.set(this.keycloak.tokenParsed?.['preferred_username'] ?? '');
  }
}
