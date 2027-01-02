// Evenement Kafka publie par ebank-service apres chaque operation
export interface OperationEvent {
  operationId: number;
  accountId: string;
  customerId: number;
  type: 'DEBIT' | 'CREDIT';
  amount: number;
  balanceAfter: number;
  description: string;
  date: string;
}

// Statistiques calculees par data-analytics-service
export interface Stats {
  totalOperations: number;
  debitCount: number;
  creditCount: number;
  totalDebit: number;
  totalCredit: number;
  ready: boolean;
  timeline: { minute: string; count: number }[];
  lastOperations: OperationEvent[];
}

// Totaux d'un compte calcules par Kafka Streams
export interface AccountTotals {
  accountId: string;
  customerId: number;
  debitCount: number;
  creditCount: number;
  totalDebit: number;
  totalCredit: number;
  lastBalance: number;
}

// Releve mensuel produit par le job Spring Batch de releves-service
export interface Releve {
  id: number;
  accountId: string;
  accountType: string;
  customerId: number;
  customerName: string;
  mois: string;
  periodStart: string;
  periodEnd: string;
  openingBalance: number;
  closingBalance: number;
  totalCredit: number;
  totalDebit: number;
  operationsCount: number;
  generatedAt: string;
}

export interface JobResult {
  status: string;
  mois: string;
  relevesGeneres: number;
  comptesSansOperation: number;
  erreurs?: string[];
}
