import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { Credit } from '../model/credit.model';
import { CreditService } from '../services/credit-service';
import { AdvisorCredits } from './advisor-credits';

const credit: Credit = {
  reference: 'CR-2026-TEST0001', customerId: 1, montant: 5000, duree: 12, statut: 'EN_ATTENTE',
  canal: 'TELEGRAM', motif: null, dateDepot: '2026-12-30T10:00:00', dateDecision: null,
};
const stats = { total: 1, enAttente: 1, acceptees: 0, refusees: 0, delaiMoyenMinutes: null };

describe('AdvisorCredits', () => {
  const setup = async (decide: () => unknown) => {
    const service = { getAll: vi.fn(() => of([credit])), getStatistics: vi.fn(() => of(stats)), decide: vi.fn(decide) };
    TestBed.configureTestingModule({
      imports: [AdvisorCredits],
      providers: [{ provide: CreditService, useValue: service }],
    });
    const fixture = TestBed.createComponent(AdvisorCredits);
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;
    const accept = () => page.querySelector<HTMLButtonElement>('.btn-success')!;
    const writeMotif = async (text: string) => {
      const input = page.querySelector<HTMLInputElement>('input[type=text]')!;
      input.value = text;
      input.dispatchEvent(new Event('input'));
      await fixture.whenStable();
    };
    return { service, fixture, page, accept, writeMotif };
  };

  it('exige un motif avant la decision', async () => {
    const { accept, writeMotif } = await setup(() => of(credit));
    expect(accept().disabled).toBe(true);
    await writeMotif('   ');
    expect(accept().disabled).toBe(true);
    await writeMotif('Bon dossier');
    expect(accept().disabled).toBe(false);
  });

  it('envoie le motif, met a jour le statut et les statistiques', async () => {
    const { service, fixture, page, accept, writeMotif } = await setup(() =>
      of({ ...credit, statut: 'ACCEPTEE', motif: 'Bon dossier' }),
    );
    await writeMotif(' Bon dossier ');
    accept().click();
    await fixture.whenStable();
    expect(service.decide).toHaveBeenCalledWith('CR-2026-TEST0001', true, 'Bon dossier');
    expect(page.querySelector('.badge')?.textContent).toContain('Acceptée');
    expect(page.querySelector('.btn-success')).toBeNull();
    expect(service.getStatistics).toHaveBeenCalledTimes(2);
  });

  it('affiche le message du serveur si la demande est deja traitee', async () => {
    const { service, fixture, page, accept, writeMotif } = await setup(() =>
      throwError(() => new HttpErrorResponse({ status: 409, error: { detail: 'Cette demande est déjà traitée' } })),
    );
    await writeMotif('Bon dossier');
    accept().click();
    await fixture.whenStable();
    expect(page.querySelector('.alert-danger')?.textContent).toContain('déjà traitée');
    expect(service.getAll).toHaveBeenCalledTimes(2);
  });
});
