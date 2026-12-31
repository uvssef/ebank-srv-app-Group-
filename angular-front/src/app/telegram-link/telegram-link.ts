import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { errorMessageOf } from '../services/api-error';
import { TelegramAssociation, TelegramCode, TelegramService } from '../services/telegram-service';

@Component({
  imports: [DatePipe],
  selector: 'app-telegram-link',
  templateUrl: './telegram-link.html',
})
export class TelegramLink {
  private telegramService = inject(TelegramService);
  association = signal<TelegramAssociation | undefined>(undefined);
  code = signal<TelegramCode | undefined>(undefined);
  errorMessage = signal('');

  constructor() {
    this.loadAssociation();
  }

  loadAssociation() {
    this.errorMessage.set('');
    this.telegramService.getAssociation().subscribe({
      next: (association) => {
        this.association.set(association);
        if (association.associe) this.code.set(undefined);
      },
      error: (error) =>
        this.errorMessage.set(errorMessageOf(error, "Impossible de lire l'association.")),
    });
  }

  createCode() {
    this.errorMessage.set('');
    this.telegramService.createCode().subscribe({
      next: (code) => this.code.set(code),
      error: (error) =>
        this.errorMessage.set(errorMessageOf(error, "Le code n'a pas pu être créé.")),
    });
  }

  unlink() {
    this.errorMessage.set('');
    this.telegramService.deleteAssociation().subscribe({
      next: () => this.loadAssociation(),
      error: (error) =>
        this.errorMessage.set(errorMessageOf(error, "Le compte n'a pas pu être dissocié.")),
    });
  }
}
