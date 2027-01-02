import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';
import { GATEWAY_URL } from '../app.settings';
import { Account } from '../model/account.model';
import { AccountTotals, Stats } from '../model/stats.model';
import { AuthService } from './auth-service';

@Service()
export class AnalyticsService {
  private http = inject(HttpClient);
  private authService = inject(AuthService);

  // Temps reel : Server-Sent Events de data-analytics-service.
  // EventSource ne peut pas envoyer le JWT, on lit donc le flux avec fetch + l'en-tete Authorization.
  stream(): Observable<Stats> {
    return new Observable<Stats>((subscriber) => {
      const controller = new AbortController();
      (async () => {
        const token = await this.authService.getToken();
        const response = await fetch(GATEWAY_URL + '/data-analytics-service/analytics/stream', {
          headers: { Authorization: `Bearer ${token}`, Accept: 'text/event-stream' },
          signal: controller.signal,
        });
        if (!response.ok || !response.body) throw new Error('HTTP ' + response.status);
        const reader = response.body.pipeThrough(new TextDecoderStream()).getReader();
        let buffer = '';
        while (true) {
          const { value, done } = await reader.read();
          if (done) break;
          buffer += value;
          // un evenement SSE se termine par une ligne vide
          const events = buffer.split(/\r?\n\r?\n/);
          buffer = events.pop() ?? '';
          for (const event of events) {
            const data = event
              .split(/\r?\n/)
              .filter((line) => line.startsWith('data:'))
              .map((line) => line.slice(5))
              .join('\n');
            if (data) subscriber.next(JSON.parse(data) as Stats);
          }
        }
        subscriber.complete();
      })().catch((error) => {
        if (!controller.signal.aborted) subscriber.error(error);
      });
      // quand on quitte la page : on ferme la connexion
      return () => controller.abort();
    });
  }

  // totaux par compte calcules par Kafka Streams ; dates vides = depuis le debut
  getTotalsByAccount(debut: string, fin: string): Observable<AccountTotals[]> {
    const params: Record<string, string> = {};
    if (debut) params['debut'] = debut;
    if (fin) params['fin'] = fin;
    return this.http.get<AccountTotals[]>(GATEWAY_URL + '/data-analytics-service/analytics/comptes', { params });
  }

  getAccounts(): Observable<Account[]> {
    return this.http.get<Account[]>(GATEWAY_URL + '/ebank-service/accounts');
  }

  // chaque operation publie un evenement dans Kafka
  operation(accountId: string, type: 'debit' | 'credit', amount: number, description: string) {
    return this.http.post(
      `${GATEWAY_URL}/ebank-service/accounts/${encodeURIComponent(accountId)}/${type}`,
      { amount, description },
    );
  }
}
