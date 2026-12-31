import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { CreditService } from '../services/credit-service';
import { MyCredits } from './my-credits';

describe('MyCredits', () => {
  it('affiche la reference, le statut et le motif du conseiller', async () => {
    const credit = {
      reference: 'CR-2026-TEST0002', customerId: 1, montant: 5000, duree: 12, statut: 'REFUSEE',
      canal: 'ANGULAR', motif: 'Revenus insuffisants', dateDepot: '2026-12-30T10:00:00', dateDecision: '2026-12-30T11:00:00',
    };
    TestBed.configureTestingModule({
      imports: [MyCredits],
      providers: [provideRouter([]), { provide: CreditService, useValue: { getMine: () => of([credit]) } }],
    });
    const fixture = TestBed.createComponent(MyCredits);
    await fixture.whenStable();
    const text = (fixture.nativeElement as HTMLElement).textContent;
    expect(text).toContain('CR-2026-TEST0002');
    expect(text).toContain('Refusée');
    expect(text).toContain('Revenus insuffisants');
  });
});
