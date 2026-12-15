export type TransactionType = 'INCOME' | 'EXPENSE';

export interface Transaction {
  readonly id: string;
  readonly categoryId: string;
  readonly categoryName: string;
  readonly type: TransactionType;
  readonly amount: number;
  readonly currency: string;
  readonly description: string | null;
  readonly transactionDate: string;
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface TransactionPage {
  readonly content: readonly Transaction[];
  readonly page: number;
  readonly size: number;
  readonly totalElements: number;
  readonly totalPages: number;
}

export interface TransactionFilters {
  readonly from?: string;
  readonly to?: string;
  readonly type?: TransactionType;
  readonly categoryId?: string;
  readonly q?: string;
  readonly page?: number;
  readonly size?: number;
}

export interface CreateTransactionRequest {
  readonly type: TransactionType;
  readonly amount: number;
  readonly description?: string;
  readonly categoryId: string;
  readonly transactionDate: string;
}

export const TRANSACTION_TYPE_LABELS: Record<TransactionType, string> = {
  INCOME: 'Receita',
  EXPENSE: 'Despesa',
};

export function transactionTypeLabel(type: TransactionType): string {
  return TRANSACTION_TYPE_LABELS[type];
}
