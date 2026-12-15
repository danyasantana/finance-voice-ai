import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { NgIcon } from '@ng-icons/core';
import { apiErrorMessage } from '../../core/http/api-error';
import { Category } from '../../core/models/category.model';
import {
  CreateTransactionRequest,
  Transaction,
  TransactionType,
  transactionTypeLabel,
} from '../../core/models/transaction.model';
import { CategoryService } from '../../core/services/category.service';
import { TransactionService } from '../../core/services/transaction.service';
import { AppStatusService } from '../../core/status/app-status.service';
import { Card } from '../../shared/ui/card/card';
import { EmptyState } from '../../shared/ui/empty-state/empty-state';
import { PageHeader } from '../../shared/ui/page-header/page-header';
import { Spinner } from '../../shared/ui/spinner/spinner';
import { formatCurrency, formatDate, todayIso } from '../../shared/utils/format';

const PAGE_SIZE = 10;

@Component({
  selector: 'app-transactions',
  imports: [PageHeader, Card, EmptyState, Spinner, NgIcon, ReactiveFormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './transactions.html',
  styleUrl: './transactions.scss',
})
export class Transactions implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly transactionService = inject(TransactionService);
  private readonly categoryService = inject(CategoryService);
  private readonly status = inject(AppStatusService);
  private readonly destroyRef = inject(DestroyRef);

  private requestId = 0;

  protected readonly transactions = signal<readonly Transaction[]>([]);
  protected readonly categories = signal<readonly Category[]>([]);
  protected readonly loading = signal(false);
  protected readonly submitting = signal(false);
  protected readonly deletingId = signal<string | null>(null);
  protected readonly pendingDeleteId = signal<string | null>(null);
  protected readonly page = signal(0);
  protected readonly totalPages = signal(0);
  protected readonly totalElements = signal(0);
  protected readonly listError = signal<string | null>(null);
  protected readonly categoryError = signal<string | null>(null);
  protected readonly createError = signal<string | null>(null);
  protected readonly feedback = signal<string | null>(null);

  protected readonly filters = this.fb.nonNullable.group({
    q: '',
    from: '',
    to: '',
    type: '' as TransactionType | '',
    categoryId: '',
  });

  protected readonly createForm = this.fb.group({
    type: this.fb.nonNullable.control<TransactionType>('EXPENSE'),
    amount: this.fb.control<number | null>(null, [Validators.required, Validators.min(0.01)]),
    description: this.fb.nonNullable.control(''),
    categoryId: this.fb.nonNullable.control('', [Validators.required]),
    transactionDate: this.fb.nonNullable.control(todayIso(), [Validators.required]),
  });

  ngOnInit(): void {
    this.loadCategories();
    this.loadTransactions();
  }

  protected loadCategories(): void {
    this.categoryError.set(null);

    this.categoryService
      .list()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (categories) => {
          this.categories.set(categories);
          this.ensureCreateCategory();
        },
        error: (error: unknown) => {
          this.categoryError.set(apiErrorMessage(error));
        },
      });
  }

  protected loadTransactions(page = this.page()): void {
    const requestId = ++this.requestId;
    const filters = this.filters.getRawValue();

    this.page.set(page);
    this.loading.set(true);
    this.listError.set(null);
    this.status.setStatus('Carregando transações...');

    this.transactionService
      .list({
        from: filters.from || undefined,
        to: filters.to || undefined,
        type: filters.type || undefined,
        categoryId: filters.categoryId || undefined,
        q: filters.q || undefined,
        page,
        size: PAGE_SIZE,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (result) => {
          if (requestId !== this.requestId) {
            return;
          }

          this.transactions.set(result.content);
          this.page.set(result.page);
          this.totalPages.set(result.totalPages);
          this.totalElements.set(result.totalElements);
          this.loading.set(false);
          this.status.reset();
        },
        error: (error: unknown) => {
          if (requestId !== this.requestId) {
            return;
          }

          this.loading.set(false);
          this.listError.set(apiErrorMessage(error));
          this.status.reset();
        },
      });
  }

  protected applyFilters(): void {
    this.feedback.set(null);
    this.loadTransactions(0);
  }

  protected clearFilters(): void {
    this.filters.reset();
    this.feedback.set(null);
    this.loadTransactions(0);
  }

  protected onFilterTypeChange(): void {
    this.filters.controls.categoryId.setValue('');
  }

  protected onFilterCategoryChange(): void {
    // The category filter is explicit; the user still confirms with "Filtrar".
  }

  protected previousPage(): void {
    if (this.page() > 0) {
      this.loadTransactions(this.page() - 1);
    }
  }

  protected nextPage(): void {
    if (this.page() < this.totalPages() - 1) {
      this.loadTransactions(this.page() + 1);
    }
  }

  protected refresh(): void {
    this.feedback.set(null);
    this.loadTransactions(this.page());
  }

  protected submitCreate(): void {
    this.createError.set(null);
    this.feedback.set(null);

    if (this.createForm.invalid) {
      this.createForm.markAllAsTouched();
      return;
    }

    const raw = this.createForm.getRawValue();

    if (raw.amount === null || !raw.categoryId) {
      return;
    }

    const request: CreateTransactionRequest = {
      type: raw.type,
      amount: raw.amount,
      description: raw.description.trim() || undefined,
      categoryId: raw.categoryId,
      transactionDate: raw.transactionDate,
    };

    this.submitting.set(true);
    this.status.setStatus('Registrando transação...');

    this.transactionService
      .create(request)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.submitting.set(false);
          this.createForm.controls.amount.reset(null);
          this.createForm.controls.description.reset('');
          this.feedback.set('Transação registrada com sucesso.');
          this.status.reset();
          this.loadTransactions(0);
        },
        error: (error: unknown) => {
          this.submitting.set(false);
          this.createError.set(apiErrorMessage(error));
          this.status.reset();
        },
      });
  }

  protected onCreateTypeChange(): void {
    this.ensureCreateCategory();
  }

  protected requestDelete(id: string): void {
    this.pendingDeleteId.set(id);
    this.listError.set(null);
  }

  protected cancelDelete(): void {
    this.pendingDeleteId.set(null);
  }

  protected confirmDelete(): void {
    const id = this.pendingDeleteId();

    if (!id) {
      return;
    }

    this.deletingId.set(id);
    this.status.setStatus('Excluindo transação...');

    this.transactionService
      .delete(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.deletingId.set(null);
          this.pendingDeleteId.set(null);
          this.feedback.set('Transação excluída.');
          this.status.reset();

          const targetPage =
            this.transactions().length === 1 && this.page() > 0 ? this.page() - 1 : this.page();

          this.loadTransactions(targetPage);
        },
        error: (error: unknown) => {
          this.deletingId.set(null);
          this.pendingDeleteId.set(null);
          this.listError.set(apiErrorMessage(error));
          this.status.reset();
        },
      });
  }

  protected filterCategories(): readonly Category[] {
    const type = this.filters.controls.type.value;

    return type
      ? this.categories().filter((category) => category.type === type)
      : this.categories();
  }

  protected createCategories(): readonly Category[] {
    return this.categories().filter(
      (category) => category.type === this.createForm.controls.type.value,
    );
  }

  protected hasActiveFilters(): boolean {
    const filters = this.filters.getRawValue();

    return Boolean(
      filters.q.trim() || filters.from || filters.to || filters.type || filters.categoryId,
    );
  }

  protected resultsLabel(): string {
    const total = this.totalElements();

    if (total === 0) {
      return 'Nenhum lançamento encontrado';
    }

    const first = this.page() * PAGE_SIZE + 1;
    const last = Math.min(total, (this.page() + 1) * PAGE_SIZE);

    return `${first}–${last} de ${total} ${total === 1 ? 'lançamento' : 'lançamentos'}`;
  }

  protected pageLabel(): string {
    return `Página ${this.page() + 1} de ${Math.max(this.totalPages(), 1)}`;
  }

  protected typeLabel(type: TransactionType): string {
    return transactionTypeLabel(type);
  }

  protected amountLabel(transaction: Transaction): string {
    const prefix = transaction.type === 'INCOME' ? '+' : '−';

    return `${prefix} ${formatCurrency(transaction.amount, transaction.currency)}`;
  }

  protected dateLabel(transaction: Transaction): string {
    return formatDate(transaction.transactionDate);
  }

  protected descriptionLabel(transaction: Transaction): string {
    return transaction.description?.trim() || transaction.categoryName || 'Sem descrição';
  }

  protected showFieldError(field: 'amount' | 'categoryId' | 'transactionDate'): boolean {
    const control = this.createForm.controls[field];

    return control.invalid && (control.touched || control.dirty);
  }

  private ensureCreateCategory(): void {
    const selected = this.createForm.controls.categoryId.value;
    const options = this.createCategories();

    if (selected && options.some((category) => category.id === selected)) {
      return;
    }

    this.createForm.controls.categoryId.setValue(options[0]?.id ?? '');
  }
}
