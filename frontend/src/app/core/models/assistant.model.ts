import { Transaction } from './transaction.model';

export type ChatRole = 'USER' | 'ASSISTANT';

export interface ChatMessage {
  readonly id: string;
  readonly role: ChatRole;
  readonly content: string;
  readonly createdAt: string | null;
  readonly pending?: boolean;
}

export interface PendingActionPreview {
  readonly type: 'INCOME' | 'EXPENSE';
  readonly amount: number;
  readonly currency: string;
  readonly description: string | null;
  readonly categoryName: string;
  readonly transactionDate: string | null;
}

export interface PendingAction {
  readonly id: string;
  readonly type: string;
  readonly status: string;
  readonly expiresAt: string | null;
  readonly preview: PendingActionPreview;
}

export interface ChatReply {
  readonly reply: string;
  readonly sessionId: string;
  readonly pendingAction: PendingAction | null;
}

export interface ConfirmedAction {
  readonly executed: Transaction;
  readonly message: string;
}
