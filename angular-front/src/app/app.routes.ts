import { Routes } from '@angular/router';
import { Accounts } from './accounts/accounts';
import { AdvisorCredits } from './advisor-credits/advisor-credits';
import { Bot } from './bot/bot';
import { CreditFormPage } from './credit-form/credit-form';
import { Forbidden } from './forbidden/forbidden';
import { authGuard } from './guards/auth-guard';
import { Home } from './home/home';
import { MyCredits } from './my-credits/my-credits';
import { Releves } from './releves/releves';
import { Statistics } from './statistics/statistics';
import { TelegramLink } from './telegram-link/telegram-link';

export const routes: Routes = [
  { path: '', component: Home, pathMatch: 'full' },
  { path: 'acces-refuse', component: Forbidden },
  { path: 'bot', component: Bot, canActivate: [authGuard()] },
  { path: 'credit', component: CreditFormPage, canActivate: [authGuard('CLIENT')] },
  { path: 'mes-demandes', component: MyCredits, canActivate: [authGuard('CLIENT')] },
  { path: 'telegram', component: TelegramLink, canActivate: [authGuard('CLIENT')] },
  { path: 'accounts', component: Accounts, canActivate: [authGuard('CONSEILLER')] },
  { path: 'conseiller', component: AdvisorCredits, canActivate: [authGuard('CONSEILLER')] },
  { path: 'statistiques', component: Statistics, canActivate: [authGuard('CONSEILLER')] },
  { path: 'releves', component: Releves, canActivate: [authGuard()] },
  { path: '**', redirectTo: '' },
];
