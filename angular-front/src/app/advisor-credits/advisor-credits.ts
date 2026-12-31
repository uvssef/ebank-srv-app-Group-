import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { USE_FAKE_CREDITS } from '../app.settings';
import { Credit, STATUS_BADGES, STATUS_LABELS } from '../model/credit.model';
import { CreditService } from '../services/credit-service';

@Component({
  imports: [DatePipe],
  selector: 'app-advisor-credits',
  templateUrl: './advisor-credits.html',
})
export class AdvisorCredits {
  private creditService = inject(CreditService);
  fakeData = USE_FAKE_CREDITS;
  labels = STATUS_LABELS;
  badges = STATUS_BADGES;
  credits = signal<Credit[] | undefined>(undefined);
  processingId = signal<number | undefined>(undefined);
  errorMessage = signal('');

  constructor() {
    this.creditService.getAll().subscribe({
      next: (credits) => this.credits.set(credits),
      error: () => this.errorMessage.set('Impossible de charger les demandes.'),
    });
  }

  decide(credit: Credit, accepted: boolean) {
    this.processingId.set(credit.id);
    this.errorMessage.set('');
    const decision$ = accepted
      ? this.creditService.accept(credit.id)
      : this.creditService.refuse(credit.id);
    decision$.subscribe({
      next: (updated) => {
        this.credits.update((list) => list?.map((c) => (c.id === updated.id ? updated : c)));
        this.processingId.set(undefined);
      },
      error: () => {
        this.errorMessage.set("La décision n'a pas pu être enregistrée.");
        this.processingId.set(undefined);
      },
    });
  }
}
