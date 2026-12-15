import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { NgIcon } from '@ng-icons/core';
import { apiErrorMessage } from '../../core/http/api-error';
import { CategoryReport, CategoryReportItem, MonthlyReport } from '../../core/models/report.model';
import { ReportService } from '../../core/services/report.service';
import { AppStatusService } from '../../core/status/app-status.service';
import { Card } from '../../shared/ui/card/card';
import { EmptyState } from '../../shared/ui/empty-state/empty-state';
import { PageHeader } from '../../shared/ui/page-header/page-header';
import { Spinner } from '../../shared/ui/spinner/spinner';
import { formatCurrency, formatDate, monthLabel, monthLabelLong } from '../../shared/utils/format';

interface EvolutionPoint {
  readonly label: string;
  readonly month: string;
  readonly income: number;
  readonly expense: number;
  readonly balance: number;
  readonly incomeHeight: number;
  readonly expenseHeight: number;
}

@Component({
  selector: 'app-reports',
  imports: [PageHeader, Card, EmptyState, Spinner, NgIcon, ReactiveFormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './reports.html',
  styleUrl: './reports.scss',
})
export class Reports implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly reportService = inject(ReportService);
  private readonly status = inject(AppStatusService);
  private readonly destroyRef = inject(DestroyRef);

  private monthlyRequestId = 0;
  private categoryRequestId = 0;

  protected readonly filters = this.fb.nonNullable.group({
    from: '',
    to: '',
  });

  protected readonly monthly = signal<MonthlyReport | null>(null);
  protected readonly categoryReport = signal<CategoryReport | null>(null);
  protected readonly monthlyLoading = signal(false);
  protected readonly categoryLoading = signal(false);
  protected readonly monthlyError = signal<string | null>(null);
  protected readonly categoryError = signal<string | null>(null);
  protected readonly periodError = signal<string | null>(null);

  protected readonly maxMonthlyValue = computed(() => {
    const months = this.monthly()?.months ?? [];
    return Math.max(1, ...months.map((month) => Math.max(month.income, month.expense)));
  });

  protected readonly evolutionPoints = computed<readonly EvolutionPoint[]>(() => {
    const max = this.maxMonthlyValue();
    return (this.monthly()?.months ?? []).map((month) => ({
      label: monthLabel(month.month),
      month: month.month,
      income: month.income,
      expense: month.expense,
      balance: month.balance,
      incomeHeight: this.barHeight(month.income, max),
      expenseHeight: this.barHeight(month.expense, max),
    }));
  });

  protected readonly hasMonthlyData = computed(() =>
    (this.monthly()?.months ?? []).some((month) => month.income > 0 || month.expense > 0),
  );

  protected readonly maxCategoryTotal = computed(() => {
    const values = (this.categoryReport()?.categories ?? []).map((category) => category.total);
    return Math.max(1, ...values);
  });

  protected readonly periodLabel = computed(() => {
    const monthly = this.monthly();
    if (!monthly?.from || !monthly?.to) {
      return 'Período padrão';
    }
    return `${formatDate(monthly.from)} a ${formatDate(monthly.to)}`;
  });

  ngOnInit(): void {
    this.loadReports();
  }

  protected applyFilters(): void {
    const { from, to } = this.filters.getRawValue();
    if (from && to && from > to) {
      this.periodError.set('A data inicial não pode ser posterior à data final.');
      return;
    }
    this.periodError.set(null);
    this.loadReports();
  }

  protected clearFilters(): void {
    this.filters.reset({ from: '', to: '' });
    this.periodError.set(null);
    this.loadReports();
  }

  protected refresh(): void {
    this.periodError.set(null);
    this.loadReports();
  }

  protected loadReports(): void {
    const { from, to } = this.filters.getRawValue();
    const filters = { from: from || undefined, to: to || undefined };

    this.loadMonthly(filters);
    this.loadCategories(filters);
  }

  private loadMonthly(filters: { from?: string; to?: string }): void {
    const requestId = ++this.monthlyRequestId;
    this.monthlyLoading.set(true);
    this.monthlyError.set(null);
    this.status.setStatus('Carregando relatórios...');

    this.reportService
      .getMonthly(filters)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (report) => {
          if (requestId !== this.monthlyRequestId) return;
          this.monthly.set(report);
          this.monthlyLoading.set(false);
          this.syncStatus();
        },
        error: (error: unknown) => {
          if (requestId !== this.monthlyRequestId) return;
          this.monthlyLoading.set(false);
          this.monthlyError.set(apiErrorMessage(error));
          this.syncStatus();
        },
      });
  }

  private loadCategories(filters: { from?: string; to?: string }): void {
    const requestId = ++this.categoryRequestId;
    this.categoryLoading.set(true);
    this.categoryError.set(null);
    this.status.setStatus('Carregando relatórios...');

    this.reportService
      .getByCategory({ ...filters, type: 'EXPENSE' })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (report) => {
          if (requestId !== this.categoryRequestId) return;
          this.categoryReport.set(report);
          this.categoryLoading.set(false);
          this.syncStatus();
        },
        error: (error: unknown) => {
          if (requestId !== this.categoryRequestId) return;
          this.categoryLoading.set(false);
          this.categoryError.set(apiErrorMessage(error));
          this.syncStatus();
        },
      });
  }

  private syncStatus(): void {
    if (!this.monthlyLoading() && !this.categoryLoading()) {
      this.status.reset();
    }
  }

  protected formatMoney(amount: number): string {
    return formatCurrency(amount);
  }

  protected monthName(month: string): string {
    return monthLabelLong(month);
  }

  protected monthShort(month: string): string {
    return monthLabel(month);
  }

  protected categoryWidth(total: number): number {
    return Math.max(6, (total / this.maxCategoryTotal()) * 100);
  }

  protected categoryPercentLabel(category: CategoryReportItem): string {
    return `${category.percentage.toLocaleString('pt-BR', { minimumFractionDigits: 0, maximumFractionDigits: 1 })}%`;
  }

  protected countLabel(count: number): string {
    return count === 1 ? '1 lançamento' : `${count} lançamentos`;
  }

  protected balanceTone(value: number): string {
    if (value > 0) return 'is-positive';
    if (value < 0) return 'is-negative';
    return '';
  }

  private barHeight(value: number, max: number): number {
    if (value <= 0) return 0;
    return Math.max(6, Math.round((value / max) * 100));
  }
}
