import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  Injector,
  OnInit,
  afterNextRender,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { NgIcon } from '@ng-icons/core';
import { apiErrorMessage } from '../../core/http/api-error';
import {
  Category,
  CategoryFilter,
  CategoryType,
  categoryTypeLabel,
  CreateCategoryRequest,
} from '../../core/models/category.model';
import { CategoryService } from '../../core/services/category.service';
import { AppStatusService } from '../../core/status/app-status.service';
import { Card } from '../../shared/ui/card/card';
import { EmptyState } from '../../shared/ui/empty-state/empty-state';
import { PageHeader } from '../../shared/ui/page-header/page-header';
import { Spinner } from '../../shared/ui/spinner/spinner';

function trimmedRequired(control: AbstractControl): ValidationErrors | null {
  const value = control.value;

  return typeof value === 'string' && value.trim().length > 0 ? null : { required: true };
}

@Component({
  selector: 'app-categories',
  imports: [PageHeader, Card, EmptyState, Spinner, NgIcon, ReactiveFormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './categories.html',
  styleUrl: './categories.scss',
})
export class Categories implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly categoryService = inject(CategoryService);
  private readonly status = inject(AppStatusService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly injector = inject(Injector);

  private readonly renameInput = viewChild<ElementRef<HTMLInputElement>>('renameInput');

  protected readonly categories = signal<readonly Category[]>([]);
  protected readonly loading = signal(false);
  protected readonly submitting = signal(false);
  protected readonly savingRename = signal(false);
  protected readonly deletingId = signal<string | null>(null);
  protected readonly typeFilter = signal<CategoryFilter>('ALL');
  protected readonly renamingId = signal<string | null>(null);
  protected readonly pendingDeleteId = signal<string | null>(null);
  protected readonly listError = signal<string | null>(null);
  protected readonly createError = signal<string | null>(null);
  protected readonly actionError = signal<string | null>(null);
  protected readonly renameError = signal<string | null>(null);
  protected readonly feedback = signal<string | null>(null);

  protected readonly filteredCategories = computed(() => {
    const filter = this.typeFilter();

    return filter === 'ALL'
      ? this.categories()
      : this.categories().filter((category) => category.type === filter);
  });

  protected readonly incomeCount = computed(
    () => this.categories().filter((category) => category.type === 'INCOME').length,
  );

  protected readonly expenseCount = computed(
    () => this.categories().filter((category) => category.type === 'EXPENSE').length,
  );

  protected readonly createForm = this.fb.group({
    name: this.fb.nonNullable.control('', [trimmedRequired, Validators.maxLength(255)]),
    type: this.fb.nonNullable.control<CategoryType>('EXPENSE'),
  });

  protected readonly renameForm = this.fb.group({
    name: this.fb.nonNullable.control('', [trimmedRequired, Validators.maxLength(255)]),
  });

  ngOnInit(): void {
    this.loadCategories();
  }

  protected loadCategories(): void {
    this.loading.set(true);
    this.listError.set(null);
    this.status.setStatus('Carregando categorias...');

    this.categoryService
      .list()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (categories) => {
          this.categories.set(categories);
          this.loading.set(false);
          this.status.reset();
        },
        error: (error: unknown) => {
          this.loading.set(false);
          this.listError.set(apiErrorMessage(error));
          this.status.reset();
        },
      });
  }

  protected setTypeFilter(filter: CategoryFilter): void {
    this.typeFilter.set(filter);
    this.cancelRename();
    this.pendingDeleteId.set(null);
    this.actionError.set(null);
  }

  protected submitCreate(): void {
    this.createError.set(null);
    this.feedback.set(null);
    this.actionError.set(null);

    if (this.createForm.invalid) {
      this.createForm.markAllAsTouched();
      return;
    }

    const raw = this.createForm.getRawValue();
    const name = raw.name.trim();
    const request: CreateCategoryRequest = { name, type: raw.type };

    this.submitting.set(true);
    this.status.setStatus('Criando categoria...');

    this.categoryService
      .create(request)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (category) => {
          this.submitting.set(false);
          this.createForm.controls.name.reset('');
          this.feedback.set(`Categoria "${category.name}" criada.`);
          this.status.reset();
          this.loadCategories();
        },
        error: (error: unknown) => {
          this.submitting.set(false);
          this.createError.set(apiErrorMessage(error));
          this.status.reset();
        },
      });
  }

  protected startRename(category: Category): void {
    this.pendingDeleteId.set(null);
    this.renamingId.set(category.id);
    this.renameError.set(null);
    this.actionError.set(null);
    this.feedback.set(null);
    this.renameForm.setValue({ name: category.name });

    afterNextRender(
      () => {
        const input = this.renameInput()?.nativeElement;
        input?.focus();
        input?.select();
      },
      { injector: this.injector },
    );
  }

  protected cancelRename(): void {
    this.renamingId.set(null);
    this.renameError.set(null);
    this.renameForm.reset({ name: '' });
  }

  protected submitRename(): void {
    const id = this.renamingId();

    if (!id) {
      return;
    }

    this.renameError.set(null);
    this.actionError.set(null);

    if (this.renameForm.invalid) {
      this.renameForm.markAllAsTouched();
      return;
    }

    const name = this.renameForm.controls.name.value.trim();
    const current = this.categories().find((category) => category.id === id);

    if (current?.name === name) {
      this.cancelRename();
      return;
    }

    this.savingRename.set(true);
    this.status.setStatus('Renomeando categoria...');

    this.categoryService
      .rename(id, name)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (category) => {
          this.savingRename.set(false);
          this.renamingId.set(null);
          this.feedback.set(`Categoria renomeada para "${category.name}".`);
          this.status.reset();
          this.loadCategories();
        },
        error: (error: unknown) => {
          this.savingRename.set(false);
          this.renameError.set(apiErrorMessage(error));
          this.status.reset();
        },
      });
  }

  protected requestDelete(category: Category): void {
    this.renamingId.set(null);
    this.renameError.set(null);
    this.pendingDeleteId.set(category.id);
    this.actionError.set(null);
    this.feedback.set(null);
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
    this.actionError.set(null);
    this.status.setStatus('Excluindo categoria...');

    this.categoryService
      .delete(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.deletingId.set(null);
          this.pendingDeleteId.set(null);
          this.feedback.set('Categoria excluída.');
          this.status.reset();
          this.loadCategories();
        },
        error: (error: unknown) => {
          this.deletingId.set(null);
          this.pendingDeleteId.set(null);
          this.actionError.set(apiErrorMessage(error));
          this.status.reset();
        },
      });
  }

  protected typeLabel(type: CategoryType): string {
    return categoryTypeLabel(type);
  }

  protected iconFor(type: CategoryType): string {
    return type === 'INCOME' ? 'lucideTrendingUp' : 'lucideTrendingDown';
  }

  protected summary(): string {
    const total = this.categories().length;
    const income = this.incomeCount();
    const expense = this.expenseCount();

    return `${total} ${total === 1 ? 'categoria' : 'categorias'} · ${income} ${
      income === 1 ? 'receita' : 'receitas'
    } · ${expense} ${expense === 1 ? 'despesa' : 'despesas'}`;
  }

  protected resultsLabel(): string {
    const visible = this.filteredCategories().length;
    const total = this.categories().length;

    if (this.typeFilter() === 'ALL') {
      return total === 1 ? '1 categoria' : `${total} categorias`;
    }

    const type = this.typeFilter() === 'INCOME' ? 'receita' : 'despesa';
    const plural = visible === 1 ? type : `${type}s`;

    return `${visible} de ${total} ${plural}`;
  }

  protected emptyHeading(): string {
    if (this.categories().length === 0) {
      return 'Nenhuma categoria cadastrada';
    }

    return this.typeFilter() === 'INCOME'
      ? 'Nenhuma categoria de receita'
      : 'Nenhuma categoria de despesa';
  }

  protected emptyDescription(): string {
    return this.categories().length === 0
      ? 'Crie a primeira categoria no formulário ao lado para organizar seus lançamentos.'
      : 'Ajuste o filtro para ver outras categorias.';
  }

  protected showCreateNameError(): boolean {
    const control = this.createForm.controls.name;

    return control.invalid && (control.touched || control.dirty);
  }

  protected showRenameNameError(): boolean {
    const control = this.renameForm.controls.name;

    return control.invalid && (control.touched || control.dirty);
  }
}
