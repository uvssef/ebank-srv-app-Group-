import { DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Releve } from '../model/stats.model';
import { errorMessageOf } from '../services/api-error';
import { AuthService } from '../services/auth-service';
import { ReleveService } from '../services/releve-service';

@Component({
  imports: [DecimalPipe, FormsModule],
  selector: 'app-releves',
  templateUrl: './releves.html',
})
export class Releves {
  private releveService = inject(ReleveService);
  authService = inject(AuthService);

  releves = signal<Releve[] | undefined>(undefined);
  // mois precedent par defaut, au format 2026-12
  mois = previousMonth();
  running = signal(false);
  message = signal('');
  errorMessage = signal('');

  constructor() {
    this.load();
  }

  load() {
    this.releveService.getAll().subscribe({
      next: (releves) => this.releves.set(releves),
      error: (error) => this.errorMessage.set(errorMessageOf(error, 'Impossible de charger les relevés.')),
    });
  }

  generate() {
    this.running.set(true);
    this.message.set('');
    this.errorMessage.set('');
    this.releveService.generate(this.mois).subscribe({
      next: (result) => {
        this.running.set(false);
        if (result.status === 'COMPLETED') {
          this.message.set(
            `Job ${result.status} (${result.mois}) : ${result.relevesGeneres} relevé(s), ` +
              `${result.comptesSansOperation} compte(s) sans opération ignoré(s).`,
          );
        } else {
          this.errorMessage.set(`Job ${result.status} : ${(result.erreurs ?? []).join(', ')}`);
        }
        this.load();
      },
      error: (error) => {
        this.running.set(false);
        this.errorMessage.set(errorMessageOf(error, 'Le job Spring Batch a échoué.'));
      },
    });
  }

  download(releve: Releve) {
    this.releveService.download(releve.id).subscribe({
      next: (blob) => {
        const link = document.createElement('a');
        link.href = URL.createObjectURL(blob);
        link.download = `releve-${releve.accountId.substring(0, 8)}-${releve.mois}.csv`;
        link.click();
        URL.revokeObjectURL(link.href);
      },
      error: (error) => this.errorMessage.set(errorMessageOf(error, 'Téléchargement impossible.')),
    });
  }
}

function previousMonth(): string {
  const d = new Date();
  d.setDate(1);
  d.setMonth(d.getMonth() - 1);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
}
