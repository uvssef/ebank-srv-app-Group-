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
  operationsByAccount: Record<string, number>;
  timeline: { minute: string; count: number }[];
  lastOperations: OperationEvent[];
}

// Releve produit par le job Spring Batch de releves-service
export interface Releve {
  id: number;
  accountId: string;
  accountType: string;
  customerId: number;
  customerName: string;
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
  relevesGeneres: number;
  periode: string;
  erreurs?: string[];
}
