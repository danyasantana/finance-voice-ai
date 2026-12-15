package com.finance.voice.application.dashboard;

import com.finance.voice.application.shared.Percentage;
import com.finance.voice.application.transaction.TransactionView;
import com.finance.voice.domain.dashboard.CategoryExpense;
import com.finance.voice.domain.dashboard.DashboardRepository;
import com.finance.voice.domain.dashboard.DashboardTotals;
import com.finance.voice.domain.dashboard.MonthlyTotals;
import com.finance.voice.domain.dashboard.RecentTransaction;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Caso de uso do dashboard: consolida os totais do mês, a distribuição por
 * categoria, a evolução dos últimos meses e as transações recentes.
 */
@Service
public class DashboardService {

    static final int EVOLUTION_MONTHS = 6;
    static final int RECENT_TRANSACTIONS_LIMIT = 5;

    private final DashboardRepository dashboardRepository;

    public DashboardService(DashboardRepository dashboardRepository) {
        this.dashboardRepository = dashboardRepository;
    }

    public DashboardView summary(YearMonth month) {
        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();

        DashboardTotals totals = dashboardRepository.totalsBetween(start, end);
        List<CategoryExpenseView> expenses = expensesByCategory(start, end, totals.expense());
        List<MonthlyEvolutionView> evolution = monthlyEvolution(month);
        List<TransactionView> recent = dashboardRepository.recentTransactions(RECENT_TRANSACTIONS_LIMIT)
                .stream()
                .map(DashboardService::toTransactionView)
                .toList();

        return new DashboardView(
                month.toString(),
                totals.income(),
                totals.expense(),
                totals.balance(),
                expenses,
                evolution,
                recent
        );
    }

    private List<CategoryExpenseView> expensesByCategory(LocalDate start, LocalDate end, BigDecimal totalExpense) {
        List<CategoryExpense> expenses = dashboardRepository.expenseByCategoryBetween(start, end);

        return expenses.stream()
                .map(expense -> new CategoryExpenseView(
                        expense.categoryId().toString(),
                        expense.categoryName(),
                        expense.total(),
                        Percentage.of(expense.total(), totalExpense)))
                .toList();
    }

    private List<MonthlyEvolutionView> monthlyEvolution(YearMonth month) {
        YearMonth first = month.minusMonths(EVOLUTION_MONTHS - 1L);

        Map<YearMonth, MonthlyTotals> totals = dashboardRepository
                .monthlyTotalsBetween(first.atDay(1), month.plusMonths(1).atDay(1))
                .stream()
                .collect(Collectors.toMap(MonthlyTotals::month, Function.identity()));

        return IntStream.range(0, EVOLUTION_MONTHS)
                .mapToObj(index -> first.plusMonths(index))
                .map(current -> {
                    MonthlyTotals monthTotals = totals.get(current);
                    if (monthTotals == null) {
                        return new MonthlyEvolutionView(
                                current.toString(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
                    }
                    return new MonthlyEvolutionView(
                            current.toString(),
                            monthTotals.income(),
                            monthTotals.expense(),
                            monthTotals.balance());
                })
                .toList();
    }

    private static TransactionView toTransactionView(RecentTransaction transaction) {
        return new TransactionView(
                transaction.id().toString(),
                transaction.categoryId().toString(),
                transaction.categoryName(),
                transaction.type().getCode(),
                transaction.amount(),
                transaction.currency(),
                transaction.description(),
                transaction.transactionDate(),
                transaction.createdAt(),
                transaction.updatedAt()
        );
    }
}
