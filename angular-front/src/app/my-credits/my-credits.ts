import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Credit, STATUS_BADGES, STATUS_LABELS } from '../model/credit.model';
import { errorMessageOf } from '../services/api-error';
import { CreditService } from '../services/credit-service';

@Component({
  imports: [DatePipe, RouterLink],
  selector: 'app-my-credits',
  templateUrl: './my-credits.html',
})
export class MyCredits {
  labels = STATUS_LABELS;
  badges = STATUS_BADGES;
  credits = signal<Credit[] | undefined>(undefined);
  errorMessage = signal('');

  constructor() {
    inject(CreditService)
      .getMine()
      .subscribe({
        next: (credits) => this.credits.set(credits),
        error: (error) =>
          this.errorMessage.set(errorMessageOf(error, 'Impossible de charger vos demandes.')),
      });
  }
}
