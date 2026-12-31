import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { USE_FAKE_CREDITS } from '../app.settings';
import { Credit, STATUS_BADGES, STATUS_LABELS } from '../model/credit.model';
import { CreditService } from '../services/credit-service';

@Component({
  imports: [DatePipe, RouterLink],
  selector: 'app-my-credits',
  templateUrl: './my-credits.html',
})
export class MyCredits {
  fakeData = USE_FAKE_CREDITS;
  labels = STATUS_LABELS;
  badges = STATUS_BADGES;
  credits = signal<Credit[] | undefined>(undefined);
  errorMessage = signal('');

  constructor() {
    inject(CreditService)
      .getMine()
      .subscribe({
        next: (credits) => this.credits.set(credits),
        error: () => this.errorMessage.set('Impossible de charger vos demandes.'),
      });
  }
}
