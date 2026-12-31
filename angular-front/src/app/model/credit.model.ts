export type CreditStatus = 'EN_ATTENTE' | 'ACCEPTEE' | 'REFUSEE';

// Ce que le client envoie. Pas de customerId : le backend le lit dans le JWT
export interface CreditRequest {
  montant: number;
  dureeMois: number;
  motif: string;
}

// Ce que l'API renvoie
export interface Credit extends CreditRequest {
  id: number;
  customerId: number;
  statut: CreditStatus;
  dateDemande: string;
}

export const STATUS_LABELS: Record<CreditStatus, string> = {
  EN_ATTENTE: 'En attente',
  ACCEPTEE: 'Acceptée',
  REFUSEE: 'Refusée',
};

export const STATUS_BADGES: Record<CreditStatus, string> = {
  EN_ATTENTE: 'text-bg-warning',
  ACCEPTEE: 'text-bg-success',
  REFUSEE: 'text-bg-danger',
};
