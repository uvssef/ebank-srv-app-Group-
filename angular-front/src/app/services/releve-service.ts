import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';
import { GATEWAY_URL } from '../app.settings';
import { JobResult, Releve } from '../model/stats.model';

@Service()
export class ReleveService {
  private http = inject(HttpClient);
  private url = GATEWAY_URL + '/releves-service/releves';

  // conseiller : tous les releves / client : seulement les siens
  getAll(): Observable<Releve[]> {
    return this.http.get<Releve[]>(this.url);
  }

  // conseiller : lance le job Spring Batch pour un mois (format 2026-12)
  generate(mois: string): Observable<JobResult> {
    return this.http.post<JobResult>(this.url + '/generate', null, { params: { mois } });
  }

  // le fichier passe par HttpClient pour envoyer le JWT
  download(id: number): Observable<Blob> {
    return this.http.get(`${this.url}/${id}/download`, { responseType: 'blob' });
  }
}
