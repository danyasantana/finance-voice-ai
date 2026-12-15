export type CategoryType = 'INCOME' | 'EXPENSE';

export interface Category {
  readonly id: string;
  readonly name: string;
  readonly type: CategoryType;
}

export interface CreateCategoryRequest {
  readonly name: string;
  readonly type: CategoryType;
}

export type CategoryFilter = 'ALL' | CategoryType;

export const CATEGORY_TYPE_LABELS: Record<CategoryType, string> = {
  INCOME: 'Receita',
  EXPENSE: 'Despesa',
};

export function categoryTypeLabel(type: CategoryType): string {
  return CATEGORY_TYPE_LABELS[type];
}
