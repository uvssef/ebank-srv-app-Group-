import { Component, inject, signal } from '@angular/core';
import { USE_FAKE_TELEGRAM } from '../app.settings';
import { TelegramService } from '../services/telegram-service';

@Component({
  selector: 'app-telegram-link',
  templateUrl: './telegram-link.html',
})
export class TelegramLink {
  private telegramService = inject(TelegramService);
  fakeData = USE_FAKE_TELEGRAM;
  code = signal('');
  errorMessage = signal('');

  createCode() {
    this.errorMessage.set('');
    this.telegramService.createCode().subscribe({
      next: ({ code }) => this.code.set(code),
      error: () => this.errorMessage.set("Le code n'a pas pu être créé."),
    });
  }
}
