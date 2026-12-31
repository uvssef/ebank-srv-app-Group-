import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { CreditService } from './credit-service';
import { TelegramService } from './telegram-service';

// Verifie que les URL et les corps envoyes sont ceux de credit-service
describe('API de credit-service', () => {
  const base = 'http://localhost:9999/credit-service/api';
  let credits: CreditService;
  let telegram: TelegramService;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    credits = TestBed.inject(CreditService);
    telegram = TestBed.inject(TelegramService);
    backend = TestBed.inject(HttpTestingController);
  });
  afterEach(() => backend.verify());

  it('depose une demande', () => {
    credits.create({ montant: 50000, duree: 24 }).subscribe();
    const { request } = backend.expectOne({ method: 'POST', url: base + '/credits' });
    expect(request.body).toEqual({ montant: 50000, duree: 24 });
  });

  it('envoie une decision avec son motif', () => {
    credits.decide('CR-2026-4F9A1C2B', false, 'Revenus insuffisants').subscribe();
    const { request } = backend.expectOne({ method: 'PUT', url: base + '/credits/CR-2026-4F9A1C2B/decision' });
    expect(request.body).toEqual({ acceptee: false, motif: 'Revenus insuffisants' });
  });

  it("n'envoie que les dates remplies aux statistiques", () => {
    credits.getStatistics('2026-12-01', '').subscribe();
    backend.expectOne(base + '/credits/statistiques?debut=2026-12-01');
  });

  it('gere le code et l association Telegram', () => {
    telegram.createCode().subscribe();
    telegram.getAssociation().subscribe();
    telegram.deleteAssociation().subscribe();
    backend.expectOne({ method: 'POST', url: base + '/telegram/code' });
    backend.expectOne({ method: 'GET', url: base + '/telegram/association' });
    backend.expectOne({ method: 'DELETE', url: base + '/telegram/association' });
  });
});
