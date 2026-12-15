import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import {
  ChatMessageResponse,
  ChatRequest,
  ChatResponse,
  ConfirmedActionResponse,
  PendingActionResponse,
  TransactionPreviewResponse,
  TransactionResponse,
  VoiceRequest,
  VoiceResponse,
} from '../api/types.gen';
import { ChatMessage, ChatReply, ConfirmedAction, PendingAction } from '../models/assistant.model';
import { Transaction } from '../models/transaction.model';

@Injectable({ providedIn: 'root' })
export class AssistantService {
  private readonly http = inject(HttpClient);

  getHistory(sessionId: string): Observable<ChatMessage[]> {
    const params = new HttpParams().set('sessionId', sessionId);

    return this.http
      .get<ChatMessageResponse[]>('chat/history', { params })
      .pipe(map((messages) => messages.map(toChatMessage)));
  }

  sendMessage(sessionId: string, message: string): Observable<ChatReply> {
    const body: ChatRequest = { sessionId, message };
    return this.http.post<ChatResponse>('chat', body).pipe(map(toChatReply));
  }

  sendVoiceCommand(sessionId: string, text: string): Observable<ChatReply> {
    const body: VoiceRequest = { sessionId, text };
    return this.http.post<VoiceResponse>('voice/command', body).pipe(map(toChatReplyFromVoice));
  }

  confirmAction(actionId: string): Observable<ConfirmedAction> {
    return this.http
      .post<ConfirmedActionResponse>(`chat/actions/${encodeURIComponent(actionId)}/confirm`, {})
      .pipe(map(toConfirmedAction));
  }

  cancelAction(actionId: string): Observable<void> {
    return this.http.post<void>(`chat/actions/${encodeURIComponent(actionId)}/cancel`, {});
  }

  clearSession(sessionId: string): Observable<void> {
    return this.http.delete<void>(`chat/${encodeURIComponent(sessionId)}`);
  }
}

function toChatMessage(response: ChatMessageResponse): ChatMessage {
  return {
    id: response.id ?? cryptoRandomId(),
    role: response.role === 'USER' ? 'USER' : 'ASSISTANT',
    content: response.content ?? '',
    createdAt: response.createdAt ?? null,
  };
}

function toChatReply(response: ChatResponse): ChatReply {
  return {
    reply: response.reply ?? response.response ?? '',
    sessionId: response.sessionId ?? 'default',
    pendingAction: toPendingAction(response.pendingAction),
  };
}

function toChatReplyFromVoice(response: VoiceResponse): ChatReply {
  return {
    reply: response.text ?? '',
    sessionId: response.sessionId ?? 'default',
    pendingAction: toPendingAction(response.pendingAction),
  };
}

function toPendingAction(response?: PendingActionResponse | null): PendingAction | null {
  if (!response?.id) {
    return null;
  }

  return {
    id: response.id,
    type: response.type ?? 'CREATE_TRANSACTION',
    status: response.status ?? 'PENDING',
    expiresAt: response.expiresAt ?? null,
    preview: toPreview(response.preview),
  };
}

function toPreview(preview?: TransactionPreviewResponse): PendingAction['preview'] {
  return {
    type: preview?.type === 'INCOME' ? 'INCOME' : 'EXPENSE',
    amount: preview?.amount ?? 0,
    currency: preview?.currency ?? 'BRL',
    description: preview?.description ?? null,
    categoryName: preview?.categoryName ?? 'Categoria',
    transactionDate: preview?.transactionDate ?? null,
  };
}

function toConfirmedAction(response: ConfirmedActionResponse): ConfirmedAction {
  return {
    executed: toTransaction(response.executed),
    message: response.message ?? 'Operação confirmada.',
  };
}

function toTransaction(response?: TransactionResponse): Transaction {
  return {
    id: response?.id ?? '',
    categoryId: response?.categoryId ?? '',
    categoryName: response?.categoryName ?? 'Categoria',
    type: response?.type === 'INCOME' ? 'INCOME' : 'EXPENSE',
    amount: response?.money?.amount ?? 0,
    currency: response?.money?.currency ?? 'BRL',
    description: response?.description ?? null,
    transactionDate: response?.transactionDate ?? '',
    createdAt: response?.createdAt ?? '',
    updatedAt: response?.updatedAt ?? '',
  };
}

function cryptoRandomId(): string {
  if (typeof crypto !== 'undefined' && 'randomUUID' in crypto) {
    return crypto.randomUUID();
  }
  return `msg-${Math.random().toString(36).slice(2)}`;
}
