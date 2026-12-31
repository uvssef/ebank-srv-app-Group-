import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { errorMessageOf } from '../services/api-error';
import { CreditService } from '../services/credit-service';

@Component({
  imports: [ReactiveFormsModule],
  selector: 'app-credit-form',
  templateUrl: './credit-form.html',
})
export class CreditFormPage {
  private creditService = inject(CreditService);
  private router = inject(Router);
  sending = signal(false);
  errorMessage = signal('');

  // memes regles que CreditForm dans credit-service
  form = inject(NonNullableFormBuilder).group({
    montant: [10000, [Validators.required, Validators.min(0.01), Validators.pattern(/^\d{1,12}(\.\d{1,2})?$/)]],
    duree: [12, [Validators.required, Validators.min(1), Validators.max(360), Validators.pattern(/^\d+$/)]],
  });

  submit() {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.sending.set(true);
    this.errorMessage.set('');
    this.creditService.create(this.form.getRawValue()).subscribe({
      next: () => this.router.navigateByUrl('/mes-demandes'),
      error: (error) => {
        this.sending.set(false);
        this.errorMessage.set(errorMessageOf(error, "La demande n'a pas pu être envoyée. Réessayez."));
      },
    });
  }
}
