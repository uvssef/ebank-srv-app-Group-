import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { defer, Observable, of, throwError } from 'rxjs';
import { GATEWAY_URL, USE_FAKE_CREDITS } from '../app.settings';
import { Credit, CreditRequest, CreditStatus } from '../model/credit.model';
import { AuthService } from './auth-service';

@Service()
export class CreditService {
  private http = inject(HttpClient);
  private authService = inject(AuthService);
  private url = GATEWAY_URL + '/credit-service/credits';

  // en memoire : tout est remis a zero quand la page est rechargee
  private fakeCredits: Credit[] = [
    { id: 1, customerId: 1, montant: 50000, dureeMois: 48, motif: 'Achat voiture', statut: 'EN_ATTENTE', dateDemande: '2026-12-20T10:00:00' },
    { id: 2, customerId: 1, montant: 8000, dureeMois: 12, motif: 'Ordinateur', statut: 'ACCEPTEE', dateDemande: '2026-11-05T09:30:00' },
    { id: 3, customerId: 2, montant: 120000, dureeMois: 84, motif: 'Travaux maison', statut: 'EN_ATTENTE', dateDemande: '2026-12-28T15:45:00' },
  ];

  create(request: CreditRequest): Observable<Credit> {
    return USE_FAKE_CREDITS
      ? defer(() => of(this.fakeCreate(request)))
      : this.http.post<Credit>(this.url, request);
  }

  getMine(): Observable<Credit[]> {
    return USE_FAKE_CREDITS
      ? defer(() => of(this.fakeCredits.filter((c) => c.customerId === this.authService.customerId())))
      : this.http.get<Credit[]>(this.url + '/mes-demandes');
  }

  getAll(): Observable<Credit[]> {
    return USE_FAKE_CREDITS
      ? defer(() => of([...this.fakeCredits]))
      : this.http.get<Credit[]>(this.url);
  }

  accept(id: number): Observable<Credit> {
    return USE_FAKE_CREDITS
      ? this.fakeDecide(id, 'ACCEPTEE')
      : this.http.put<Credit>(`${this.url}/${id}/accepter`, null);
  }

  refuse(id: number): Observable<Credit> {
    return USE_FAKE_CREDITS
      ? this.fakeDecide(id, 'REFUSEE')
      : this.http.put<Credit>(`${this.url}/${id}/refuser`, null);
  }

  private fakeCreate(request: CreditRequest): Credit {
    const credit: Credit = {
      ...request,
      id: this.fakeCredits.length + 1,
      customerId: this.authService.customerId() ?? 0,
      statut: 'EN_ATTENTE',
      dateDemande: new Date().toISOString(),
    };
    this.fakeCredits = [credit, ...this.fakeCredits];
    return credit;
  }

  private fakeDecide(id: number, statut: CreditStatus): Observable<Credit> {
    return defer(() => {
      const credit = this.fakeCredits.find((c) => c.id === id);
      if (!credit || credit.statut !== 'EN_ATTENTE') {
        return throwError(() => new Error('Demande introuvable ou déjà traitée'));
      }
      const updated = { ...credit, statut };
      this.fakeCredits = this.fakeCredits.map((c) => (c.id === id ? updated : c));
      return of(updated);
    });
  }
}
