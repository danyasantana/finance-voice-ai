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
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { NgIcon } from '@ng-icons/core';
import { apiErrorMessage } from '../../core/http/api-error';
import { DashboardCategoryExpense, DashboardSummary } from '../../core/models/dashboard.model';
import { Transaction, transactionTypeLabel } from '../../core/models/transaction.model';
import { DashboardService } from '../../core/services/dashboard.service';
import { AppStatusService } from '../../core/status/app-status.service';
import { Card } from '../../shared/ui/card/card';
import { EmptyState } from '../../shared/ui/empty-state/empty-state';
import { PageHeader } from '../../shared/ui/page-header/page-header';
import { Spinner } from '../../shared/ui/spinner/spinner';
import {
  currentMonthIso,
  formatCurrency,
  formatDate,
  monthInputToIso,
  monthIsoToInput,
  monthLabel,
  monthLabelLong,
} from '../../shared/utils/format';

interface Kpi {
  readonly key: 'balance' | 'income' | 'expense' | 'result';
  readonly label: string;
  readonly icon: string;
  readonly hint: string;
  readonly tone: 'primary' | 'income' | 'expense' | 'default';
}

interface EvolutionPoint {
  readonly label: string;
  readonly income: number;
  readonly expense: number;
  readonly incomeHeight: number;
  readonly expenseHeight: number;
  readonly balance: number;
  readonly isSelected: boolean;
}

@Component({
  selector: 'app-dashboard',
  imports: [PageHeader, Card, EmptyState, Spinner, NgIcon, ReactiveFormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss',
})
export class Dashboard implements OnInit {
  private readonly dashboardService = inject(DashboardService);
  private readonly status = inject(AppStatusService);
  private readonly destroyRef = inject(DestroyRef);

  private requestId = 0;

  protected readonly monthControl = new FormControl(monthIsoToInput(currentMonthIso()), {
    nonNullable: true,
  });

  protected readonly selectedMonth = signal(currentMonthIso());
  protected readonly summary = signal<DashboardSummary | null>(null);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly monthError = signal<string | null>(null);

  protected readonly kpis: readonly Kpi[] = [
    {
      key: 'balance',
      label: 'Saldo do mês',
      icon: 'lucideWallet',
      hint: 'Saldo do mês selecionado',
      tone: 'primary',
    },
    {
      key: 'income',
      label: 'Receitas',
      icon: 'lucideTrendingUp',
      hint: 'Total recebido no período',
      tone: 'income',
    },
    {
      key: 'expense',
      label: 'Despesas',
      icon: 'lucideTrendingDown',
      hint: 'Total gasto no período',
      tone: 'expense',
    },
    {
      key: 'result',
      label: 'Resultado',
      icon: 'lucideCircleDollarSign',
      hint: 'Receitas menos despesas',
      tone: 'default',
    },
  ];

  protected readonly selectedMonthLabel = computed(() => monthLabelLong(this.selectedMonth()));

  protected readonly maxEvolutionValue = computed(() => {
    const points = this.summary()?.monthlyEvolution ?? [];
    const max = Math.max(0, ...points.map((point) => Math.max(point.income, point.expense)));

    return max > 0 ? max : 1;
  });

  protected readonly evolutionPoints = computed<readonly EvolutionPoint[]>(() => {
    const summary = this.summary();
    const max = this.maxEvolutionValue();

    return (summary?.monthlyEvolution ?? []).map((point) => ({
      label: monthLabel(point.month),
      income: point.income,
      expense: point.expense,
      incomeHeight: this.barHeight(point.income, max),
      expenseHeight: this.barHeight(point.expense, max),
      balance: point.balance,
      isSelected: point.month === summary?.month,
    }));
  });

  protected readonly hasEvolutionData = computed(() =>
    (this.summary()?.monthlyEvolution ?? []).some((point) => point.income > 0 || point.expense > 0),
  );

  protected readonly topCategories = computed(() => this.summary()?.expensesByCategory ?? []);

  protected readonly maxCategoryTotal = computed(() => {
    const values = this.topCategories().map((category) => category.total);
    return Math.max(0, ...values, 1);
  });

  protected readonly recentTransactions = computed(() => this.summary()?.recentTransactions ?? []);

  protected formatMoney(amount: number, currency = 'BRL'): string {
    return formatCurrency(amount, currency);
  }

  protected evolutionTitle(label: string, value: number): string {
    return `${label}: ${formatCurrency(value)}`;
  }

  ngOnInit(): void {
    this.loadSummary();
  }

  protected loadSummary(month = this.selectedMonth()): void {
    const requestId = ++this.requestId;

    this.loading.set(true);
    this.error.set(null);
    this.status.setStatus('Carregando dashboard...');

    this.dashboardService
      .getSummary(month)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (summary) => {
          if (requestId !== this.requestId) {
            return;
          }

          this.summary.set(summary);
          this.selectedMonth.set(summary.month || month);
          this.monthControl.setValue(monthIsoToInput(summary.month || month), {
            emitEvent: false,
          });
          this.loading.set(false);
          this.status.reset();
        },
        error: (error: unknown) => {
          if (requestId !== this.requestId) {
            return;
          }

          this.loading.set(false);
          this.error.set(apiErrorMessage(error));
          this.status.reset();
        },
      });
  }

  protected applyMonth(): void {
    this.monthError.set(null);
    const month = monthInputToIso(this.monthControl.value);

    if (!month) {
      this.monthError.set('Use o formato MM-AAAA. Exemplo: 12-2026.');
      return;
    }

    this.selectedMonth.set(month);
    this.loadSummary(month);
  }

  protected useCurrentMonth(): void {
    const current = currentMonthIso();
    this.monthError.set(null);
    this.monthControl.setValue(monthIsoToInput(current));
    this.selectedMonth.set(current);
    this.loadSummary(current);
  }

  protected refresh(): void {
    this.monthError.set(null);
    this.loadSummary(this.selectedMonth());
  }

  protected kpiValue(key: Kpi['key']): string {
    const summary = this.summary();

    if (!summary) {
      return '—';
    }

    switch (key) {
      case 'balance':
        return formatCurrency(summary.balance);
      case 'income':
        return formatCurrency(summary.totalIncome);
      case 'expense':
        return formatCurrency(summary.totalExpense);
      case 'result':
        return formatCurrency(summary.totalIncome - summary.totalExpense);
    }
  }

  protected categoryWidth(total: number): number {
    return Math.max(6, (total / this.maxCategoryTotal()) * 100);
  }

  protected categoryPercentLabel(category: DashboardCategoryExpense): string {
    return `${category.percentage.toLocaleString('pt-BR', {
      minimumFractionDigits: 0,
      maximumFractionDigits: 1,
    })}%`;
  }

  protected transactionTypeLabel(transaction: Transaction): string {
    return transactionTypeLabel(transaction.type);
  }

  protected transactionAmount(transaction: Transaction): string {
    const prefix = transaction.type === 'INCOME' ? '+' : '−';
    return `${prefix} ${formatCurrency(transaction.amount, transaction.currency)}`;
  }

  protected transactionDate(transaction: Transaction): string {
    return formatDate(transaction.transactionDate);
  }

  protected transactionDescription(transaction: Transaction): string {
    return transaction.description?.trim() || transaction.categoryName || 'Sem descrição';
  }

  protected balanceLabel(balance: number): string {
    return formatCurrency(balance);
  }

  private barHeight(value: number, max: number): number {
    if (value <= 0) {
      return 0;
    }

    return Math.max(6, Math.round((value / max) * 100));
  }
}
