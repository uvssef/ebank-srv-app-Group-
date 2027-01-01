import { DatePipe, DecimalPipe, KeyValuePipe } from '@angular/common';
import { Component, computed, inject, OnDestroy, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Subscription, timer } from 'rxjs';
import { Account } from '../model/account.model';
import { Stats } from '../model/stats.model';
import { AnalyticsService } from '../services/analytics-service';
import { errorMessageOf } from '../services/api-error';

@Component({
  imports: [DatePipe, DecimalPipe, KeyValuePipe, FormsModule],
  selector: 'app-statistics',
  templateUrl: './statistics.html',
})
export class Statistics implements OnDestroy {
  private analyticsService = inject(AnalyticsService);
  private subscription?: Subscription;

  stats = signal<Stats | undefined>(undefined);
  connected = signal(false);
  accounts = signal<Account[]>([]);
  // hauteur maximale du graphique
  maxPerMinute = computed(() => Math.max(1, ...(this.stats()?.timeline ?? []).map((t) => t.count)));

  accountId = '';
  type: 'credit' | 'debit' = 'credit';
  amount = 100;
  description = '';
  message = signal('');
  errorMessage = signal('');

  constructor() {
    this.connect();
    this.analyticsService.getAccounts().subscribe({
      next: (accounts) => {
        this.accounts.set(accounts);
        if (accounts.length) this.accountId = accounts[0].id;
      },
      error: (error) => this.errorMessage.set(errorMessageOf(error, 'Impossible de charger les comptes.')),
    });
  }

  private connect() {
    this.subscription = this.analyticsService.stream().subscribe({
      next: (stats) => {
        this.stats.set(stats);
        this.connected.set(true);
      },
      // connexion perdue : nouvel essai dans 3 secondes
      error: () => this.retry(),
      complete: () => this.retry(),
    });
  }

  private retry() {
    this.connected.set(false);
    this.subscription = timer(3000).subscribe(() => this.connect());
  }

  send() {
    this.message.set('');
    this.errorMessage.set('');
    this.analyticsService
      .operation(this.accountId, this.type, this.amount, this.description || (this.type === 'credit' ? 'Versement' : 'Retrait'))
      .subscribe({
        next: () => this.message.set('Opération enregistrée : événement envoyé à Kafka.'),
        error: (error) => this.errorMessage.set(errorMessageOf(error, "L'opération a échoué.")),
      });
  }

  ngOnDestroy() {
    this.subscription?.unsubscribe();
  }
}
