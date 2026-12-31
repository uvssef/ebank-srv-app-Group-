import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { USE_FAKE_CREDITS } from '../app.settings';
import { CreditService } from '../services/credit-service';

@Component({
  imports: [ReactiveFormsModule],
  selector: 'app-credit-form',
  templateUrl: './credit-form.html',
})
export class CreditForm {
  private creditService = inject(CreditService);
  private router = inject(Router);
  fakeData = USE_FAKE_CREDITS;
  sending = signal(false);
  errorMessage = signal('');

  form = inject(NonNullableFormBuilder).group({
    montant: [10000, [Validators.required, Validators.min(1000), Validators.max(1000000)]],
    dureeMois: [12, [Validators.required, Validators.min(6), Validators.max(300)]],
    motif: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)]],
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
      error: () => {
        this.sending.set(false);
        this.errorMessage.set("La demande n'a pas pu être envoyée. Réessayez.");
      },
    });
  }
}
