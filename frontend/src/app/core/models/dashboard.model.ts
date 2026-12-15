import { Transaction } from './transaction.model';

export interface DashboardCategoryExpense {
  readonly categoryId: string;
  readonly categoryName: string;
  readonly total: number;
  readonly percentage: number;
}

export interface DashboardMonthlyEvolution {
  readonly month: string;
  readonly income: number;
  readonly expense: number;
  readonly balance: number;
}

export interface DashboardSummary {
  readonly month: string;
  readonly totalIncome: number;
  readonly totalExpense: number;
  readonly balance: number;
  readonly expensesByCategory: readonly DashboardCategoryExpense[];
  readonly monthlyEvolution: readonly DashboardMonthlyEvolution[];
  readonly recentTransactions: readonly Transaction[];
}
