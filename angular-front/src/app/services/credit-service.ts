import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';
import { GATEWAY_URL } from '../app.settings';
import { Credit, CreditForm, CreditStatistics } from '../model/credit.model';

@Service()
export class CreditService {
  private http = inject(HttpClient);
  private url = GATEWAY_URL + '/credit-service/api/credits';

  create(form: CreditForm): Observable<Credit> {
    return this.http.post<Credit>(this.url, form);
  }

  getMine(): Observable<Credit[]> {
    return this.http.get<Credit[]>(this.url + '/mes-demandes');
  }

  getAll(): Observable<Credit[]> {
    return this.http.get<Credit[]>(this.url);
  }

  decide(reference: string, acceptee: boolean, motif: string): Observable<Credit> {
    return this.http.put<Credit>(`${this.url}/${encodeURIComponent(reference)}/decision`, {
      acceptee,
      motif,
    });
  }

  // dates au format 2026-12-31 ; une date vide veut dire "sans limite"
  getStatistics(debut: string, fin: string): Observable<CreditStatistics> {
    const params: Record<string, string> = {};
    if (debut) params['debut'] = debut;
    if (fin) params['fin'] = fin;
    return this.http.get<CreditStatistics>(this.url + '/statistiques', { params });
  }
}
