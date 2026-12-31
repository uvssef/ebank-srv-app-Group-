import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { Credit } from '../model/credit.model';
import { CreditService } from '../services/credit-service';
import { AdvisorCredits } from './advisor-credits';

describe('AdvisorCredits', () => {
  it('met a jour le statut apres une acceptation', async () => {
    const credit: Credit = { id: 7, customerId: 1, montant: 5000, dureeMois: 12, motif: 'Test', statut: 'EN_ATTENTE', dateDemande: '2026-12-30T10:00:00' };
    const service = { getAll: () => of([credit]), accept: vi.fn(() => of({ ...credit, statut: 'ACCEPTEE' })) };
    TestBed.configureTestingModule({
      imports: [AdvisorCredits],
      providers: [{ provide: CreditService, useValue: service }],
    });
    const fixture = TestBed.createComponent(AdvisorCredits);
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;
    page.querySelector<HTMLButtonElement>('.btn-success')!.click();
    await fixture.whenStable();
    expect(service.accept).toHaveBeenCalledWith(7);
    expect(page.querySelector('.badge')?.textContent).toContain('Acceptée');
    expect(page.querySelector('.btn-success')).toBeNull();
  });
});
