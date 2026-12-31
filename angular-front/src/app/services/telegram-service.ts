import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable, of } from 'rxjs';
import { GATEWAY_URL, USE_FAKE_TELEGRAM } from '../app.settings';

export interface TelegramCode {
  code: string;
}

@Service()
export class TelegramService {
  private http = inject(HttpClient);

  // le backend cree un code a usage unique lie au customerId du JWT
  createCode(): Observable<TelegramCode> {
    return USE_FAKE_TELEGRAM
      ? of({ code: 'EXEMPLE' })
      : this.http.post<TelegramCode>(GATEWAY_URL + '/ebank-bot/telegram/code', null);
  }
}
