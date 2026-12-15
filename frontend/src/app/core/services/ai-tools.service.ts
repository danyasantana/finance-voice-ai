import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import {
  AiSettingsResponse,
  EmbeddingRequest,
  ModerationRequest,
  ModerationResponse,
  SemanticSearchResponse,
} from '../api/types.gen';
import { AiSettings, ModerationResult, SemanticSearchResult } from '../models/ai.model';

@Injectable({ providedIn: 'root' })
export class AiToolsService {
  private readonly http = inject(HttpClient);

  getSettings(): Observable<AiSettings> {
    return this.http.get<AiSettingsResponse>('settings/ai').pipe(map(toSettings));
  }

  checkModeration(text: string): Observable<ModerationResult> {
    const body: ModerationRequest = { text };
    return this.http.post<ModerationResponse>('moderation/check', body).pipe(map(toModeration));
  }

  semanticSearch(query: string, topK: number): Observable<SemanticSearchResult[]> {
    const body: EmbeddingRequest = { query, topK };
    return this.http
      .post<SemanticSearchResponse[]>('embedding/search', body)
      .pipe(map((items) => items.map(toSemanticResult)));
  }
}

function toSettings(response: AiSettingsResponse): AiSettings {
  return {
    provider: response.provider ?? '—',
    chatModel: response.chatModel ?? '—',
    embeddingModel: response.embeddingModel ?? '—',
  };
}

function toModeration(response: ModerationResponse): ModerationResult {
  return {
    approved: response.approved ?? false,
    reason: response.reason ?? null,
    categories: response.categories ?? [],
  };
}

function toSemanticResult(response: SemanticSearchResponse): SemanticSearchResult {
  const tx = response.transaction;
  return {
    score: response.score ?? 0,
    transaction: {
      id: tx?.id ?? '',
      categoryName: tx?.categoryName ?? 'Categoria',
      type: tx?.type === 'INCOME' ? 'INCOME' : 'EXPENSE',
      amount: tx?.money?.amount ?? 0,
      currency: tx?.money?.currency ?? 'BRL',
      description: tx?.description ?? null,
      transactionDate: tx?.transactionDate ?? '',
    },
  };
}
