export type CreditStatus = 'EN_ATTENTE' | 'ACCEPTEE' | 'REFUSEE';

// Ce que le client envoie. Pas de customerId : credit-service le lit dans le JWT
export interface CreditForm {
  montant: number;
  duree: number;
}

export interface Credit extends CreditForm {
  reference: string;
  customerId: number;
  statut: CreditStatus;
  canal: 'ANGULAR' | 'TELEGRAM';
  // motif de la decision, ecrit par le conseiller
  motif: string | null;
  dateDepot: string;
  dateDecision: string | null;
}

export interface CreditStatistics {
  total: number;
  enAttente: number;
  acceptees: number;
  refusees: number;
  delaiMoyenMinutes: number | null;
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
