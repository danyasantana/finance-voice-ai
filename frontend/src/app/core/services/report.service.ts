import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { CategoryReport, MonthlyReport, ReportType } from '../models/report.model';

interface MonthlyReportApi {
  from?: string;
  to?: string;
  totalIncome?: number;
  totalExpense?: number;
  totalBalance?: number;
  months?: { month?: string; income?: number; expense?: number; balance?: number }[];
}

interface CategoryReportApi {
  from?: string;
  to?: string;
  type?: string;
  total?: number;
  categories?: {
    categoryId?: string;
    categoryName?: string;
    total?: number;
    percentage?: number;
    transactionCount?: number;
  }[];
}

export interface ReportPeriodFilters {
  readonly from?: string;
  readonly to?: string;
}

@Injectable({ providedIn: 'root' })
export class ReportService {
  private readonly http = inject(HttpClient);

  getMonthly(filters: ReportPeriodFilters = {}): Observable<MonthlyReport> {
    return this.http
      .get<MonthlyReportApi>('reports/monthly', { params: this.periodParams(filters) })
      .pipe(map(toMonthlyReport));
  }

  getByCategory(
    filters: ReportPeriodFilters & { readonly type?: ReportType } = {},
  ): Observable<CategoryReport> {
    let params = this.periodParams(filters);
    if (filters.type) {
      params = params.set('type', filters.type);
    }

    return this.http
      .get<CategoryReportApi>('reports/by-category', { params })
      .pipe(map(toCategoryReport));
  }

  private periodParams(filters: ReportPeriodFilters): HttpParams {
    let params = new HttpParams();

    if (filters.from) params = params.set('from', filters.from);
    if (filters.to) params = params.set('to', filters.to);

    return params;
  }
}

function toMonthlyReport(response: MonthlyReportApi): MonthlyReport {
  return {
    from: response.from ?? '',
    to: response.to ?? '',
    totalIncome: response.totalIncome ?? 0,
    totalExpense: response.totalExpense ?? 0,
    totalBalance: response.totalBalance ?? 0,
    months: (response.months ?? []).map((month) => ({
      month: month.month ?? '',
      income: month.income ?? 0,
      expense: month.expense ?? 0,
      balance: month.balance ?? 0,
    })),
  };
}

function toCategoryReport(response: CategoryReportApi): CategoryReport {
  return {
    from: response.from ?? '',
    to: response.to ?? '',
    type: response.type === 'INCOME' ? 'INCOME' : 'EXPENSE',
    total: response.total ?? 0,
    categories: (response.categories ?? []).map((category) => ({
      categoryId: category.categoryId ?? '',
      categoryName: category.categoryName ?? 'Sem categoria',
      total: category.total ?? 0,
      percentage: category.percentage ?? 0,
      transactionCount: category.transactionCount ?? 0,
    })),
  };
}
