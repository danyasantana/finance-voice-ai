import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import {
  DashboardSummaryResponse,
  MonthlyEvolutionResponse,
  TransactionResponse,
} from '../api/types.gen';
import { DashboardSummary } from '../models/dashboard.model';
import { Transaction } from '../models/transaction.model';

@Injectable({ providedIn: 'root' })
export class DashboardService {
  private readonly http = inject(HttpClient);

  getSummary(month?: string): Observable<DashboardSummary> {
    const params = month ? new HttpParams().set('month', month) : undefined;

    return this.http
      .get<DashboardSummaryResponse>('dashboard/summary', { params })
      .pipe(map(toDashboardSummary));
  }
}

function toDashboardSummary(response: DashboardSummaryResponse): DashboardSummary {
  return {
    month: response.month ?? '',
    totalIncome: response.totalIncome ?? 0,
    totalExpense: response.totalExpense ?? 0,
    balance: response.balance ?? 0,
    expensesByCategory: (response.expensesByCategory ?? []).map((item) => ({
      categoryId: item.categoryId ?? '',
      categoryName: item.categoryName ?? 'Sem categoria',
      total: item.total ?? 0,
      percentage: item.percentage ?? 0,
    })),
    monthlyEvolution: (response.monthlyEvolution ?? []).map(toMonthlyEvolution),
    recentTransactions: (response.recentTransactions ?? []).map(toTransaction),
  };
}

function toMonthlyEvolution(response: MonthlyEvolutionResponse) {
  return {
    month: response.month ?? '',
    income: response.income ?? 0,
    expense: response.expense ?? 0,
    balance: response.balance ?? 0,
  };
}

function toTransaction(response: TransactionResponse): Transaction {
  return {
    id: response.id ?? '',
    categoryId: response.categoryId ?? '',
    categoryName: response.categoryName ?? 'Categoria desconhecida',
    type: response.type === 'INCOME' ? 'INCOME' : 'EXPENSE',
    amount: response.money?.amount ?? 0,
    currency: response.money?.currency ?? 'BRL',
    description: response.description ?? null,
    transactionDate: response.transactionDate ?? '',
    createdAt: response.createdAt ?? '',
    updatedAt: response.updatedAt ?? '',
  };
}
