import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { Credit, CreditStatistics, STATUS_BADGES, STATUS_LABELS } from '../model/credit.model';
import { errorMessageOf } from '../services/api-error';
import { CreditService } from '../services/credit-service';

@Component({
  imports: [DatePipe, DecimalPipe],
  selector: 'app-advisor-credits',
  templateUrl: './advisor-credits.html',
})
export class AdvisorCredits {
  private creditService = inject(CreditService);
  labels = STATUS_LABELS;
  badges = STATUS_BADGES;
  credits = signal<Credit[] | undefined>(undefined);
  statistics = signal<CreditStatistics | undefined>(undefined);
  debut = signal('');
  fin = signal('');
  // motifs en cours de saisie, ranges par reference
  motifs = signal<Record<string, string>>({});
  processing = signal('');
  errorMessage = signal('');

  constructor() {
    this.loadCredits();
    this.loadStatistics();
  }

  loadCredits() {
    this.creditService.getAll().subscribe({
      next: (credits) => this.credits.set(credits),
      error: (error) =>
        this.errorMessage.set(errorMessageOf(error, 'Impossible de charger les demandes.')),
    });
  }

  loadStatistics() {
    this.creditService.getStatistics(this.debut(), this.fin()).subscribe({
      next: (statistics) => this.statistics.set(statistics),
      error: (error) =>
        this.errorMessage.set(errorMessageOf(error, 'Impossible de charger les statistiques.')),
    });
  }

  motifOf(reference: string): string {
    return (this.motifs()[reference] ?? '').trim();
  }

  setMotif(reference: string, motif: string) {
    this.motifs.update((motifs) => ({ ...motifs, [reference]: motif }));
  }

  decide(credit: Credit, acceptee: boolean) {
    this.processing.set(credit.reference);
    this.errorMessage.set('');
    this.creditService.decide(credit.reference, acceptee, this.motifOf(credit.reference)).subscribe({
      next: (updated) => {
        this.credits.update((list) =>
          list?.map((c) => (c.reference === updated.reference ? updated : c)),
        );
        this.processing.set('');
        this.loadStatistics();
      },
      error: (error) => {
        this.errorMessage.set(errorMessageOf(error, "La décision n'a pas pu être enregistrée."));
        this.processing.set('');
        // un autre conseiller a peut-etre deja traite la demande
        this.loadCredits();
      },
    });
  }
}
