import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';
import { GATEWAY_URL } from '../app.settings';

export interface TelegramCode {
  code: string;
  expireLe: string;
}

export interface TelegramAssociation {
  associe: boolean;
  dateAssociation: string | null;
}

@Service()
export class TelegramService {
  private http = inject(HttpClient);
  private url = GATEWAY_URL + '/credit-service/api/telegram';

  // code a usage unique, lie au client connecte
  createCode(): Observable<TelegramCode> {
    return this.http.post<TelegramCode>(this.url + '/code', null);
  }

  getAssociation(): Observable<TelegramAssociation> {
    return this.http.get<TelegramAssociation>(this.url + '/association');
  }

  deleteAssociation(): Observable<void> {
    return this.http.delete<void>(this.url + '/association');
  }
}
