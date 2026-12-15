import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { TransactionRequest, TransactionResponse } from '../api/types.gen';
import {
  CreateTransactionRequest,
  Transaction,
  TransactionFilters,
  TransactionPage,
} from '../models/transaction.model';

interface PageDto {
  readonly content?: readonly TransactionResponse[];
  readonly page?: number;
  readonly size?: number;
  readonly totalElements?: number;
  readonly totalPages?: number;
}

@Injectable({ providedIn: 'root' })
export class TransactionService {
  private readonly http = inject(HttpClient);

  list(filters: TransactionFilters = {}): Observable<TransactionPage> {
    let params = new HttpParams().set('page', filters.page ?? 0).set('size', filters.size ?? 20);

    if (filters.from) {
      params = params.set('from', filters.from);
    }

    if (filters.to) {
      params = params.set('to', filters.to);
    }

    if (filters.type) {
      params = params.set('type', filters.type);
    }

    if (filters.categoryId) {
      params = params.set('categoryId', filters.categoryId);
    }

    if (filters.q?.trim()) {
      params = params.set('q', filters.q.trim());
    }

    return this.http.get<PageDto>('transactions', { params }).pipe(map(toPage));
  }

  create(request: CreateTransactionRequest): Observable<Transaction> {
    const body: TransactionRequest = {
      type: request.type,
      amount: request.amount,
      description: request.description,
      categoryId: request.categoryId,
      transactionDate: request.transactionDate,
    };

    return this.http.post<TransactionResponse>('transactions', body).pipe(map(toTransaction));
  }

  delete(id: string): Observable<void> {
    return this.http.delete<void>(`transactions/${encodeURIComponent(id)}`);
  }
}

function toPage(response: PageDto): TransactionPage {
  return {
    content: (response.content ?? []).map(toTransaction),
    page: response.page ?? 0,
    size: response.size ?? 20,
    totalElements: response.totalElements ?? 0,
    totalPages: response.totalPages ?? 0,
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
