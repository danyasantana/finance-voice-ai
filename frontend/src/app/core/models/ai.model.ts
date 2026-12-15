export interface AiSettings {
  readonly provider: string;
  readonly chatModel: string;
  readonly embeddingModel: string;
}

export interface ModerationResult {
  readonly approved: boolean;
  readonly reason: string | null;
  readonly categories: readonly string[];
}

export interface SemanticSearchResult {
  readonly score: number;
  readonly transaction: {
    readonly id: string;
    readonly categoryName: string;
    readonly type: 'INCOME' | 'EXPENSE';
    readonly amount: number;
    readonly currency: string;
    readonly description: string | null;
    readonly transactionDate: string;
  };
}
