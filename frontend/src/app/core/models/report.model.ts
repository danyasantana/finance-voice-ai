export type ReportType = 'INCOME' | 'EXPENSE';

export interface MonthlyReportMonth {
  readonly month: string;
  readonly income: number;
  readonly expense: number;
  readonly balance: number;
}

export interface MonthlyReport {
  readonly from: string;
  readonly to: string;
  readonly totalIncome: number;
  readonly totalExpense: number;
  readonly totalBalance: number;
  readonly months: readonly MonthlyReportMonth[];
}

export interface CategoryReportItem {
  readonly categoryId: string;
  readonly categoryName: string;
  readonly total: number;
  readonly percentage: number;
  readonly transactionCount: number;
}

export interface CategoryReport {
  readonly from: string;
  readonly to: string;
  readonly type: ReportType;
  readonly total: number;
  readonly categories: readonly CategoryReportItem[];
}
