package com.finance.voice.application.dashboard;

import com.finance.voice.application.transaction.TransactionView;
import com.finance.voice.domain.dashboard.CategoryExpense;
import com.finance.voice.domain.dashboard.DashboardRepository;
import com.finance.voice.domain.dashboard.DashboardTotals;
import com.finance.voice.domain.dashboard.MonthlyTotals;
import com.finance.voice.domain.dashboard.RecentTransaction;
import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.shared.TransactionId;
import com.finance.voice.domain.transaction.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    private static final YearMonth MONTH = YearMonth.of(2026, 12);
    private static final LocalDate START = LocalDate.of(2026, 12, 1);
    private static final LocalDate END = LocalDate.of(2026, 12, 31);
    private static final LocalDate EVOLUTION_START = LocalDate.of(2026, 7, 1);
    private static final LocalDate EVOLUTION_END = LocalDate.of(2027, 1, 1);

    @Mock
    private DashboardRepository dashboardRepository;

    @InjectMocks
    private DashboardService dashboardService;

    private static BigDecimal amount(String value) {
        return new BigDecimal(value);
    }

    private void givenEmptyEvolutionAndRecents() {
        when(dashboardRepository.monthlyTotalsBetween(EVOLUTION_START, EVOLUTION_END)).thenReturn(List.of());
        when(dashboardRepository.recentTransactions(DashboardService.RECENT_TRANSACTIONS_LIMIT))
                .thenReturn(List.of());
    }

    @Test
    void shouldSummarizeMonthTotalsAndBalance() {
        when(dashboardRepository.totalsBetween(START, END))
                .thenReturn(new DashboardTotals(amount("5000.00"), amount("3760.00")));
        when(dashboardRepository.expenseByCategoryBetween(START, END)).thenReturn(List.of());
        givenEmptyEvolutionAndRecents();

        DashboardView view = dashboardService.summary(MONTH);

        assertEquals("2026-12", view.month());
        assertEquals(amount("5000.00"), view.totalIncome());
        assertEquals(amount("3760.00"), view.totalExpense());
        assertEquals(amount("1240.00"), view.balance());
        assertTrue(view.expensesByCategory().isEmpty());
        assertEquals(DashboardService.EVOLUTION_MONTHS, view.monthlyEvolution().size());
        assertTrue(view.recentTransactions().isEmpty());
    }

    @Test
    void shouldCalculateExpensePercentage() {
        when(dashboardRepository.totalsBetween(START, END))
                .thenReturn(new DashboardTotals(amount("0"), amount("1000.00")));
        when(dashboardRepository.expenseByCategoryBetween(START, END)).thenReturn(List.of(
                new CategoryExpense(CategoryId.generate(), "Moradia", amount("750.00")),
                new CategoryExpense(CategoryId.generate(), "Lazer", amount("250.00"))
        ));
        givenEmptyEvolutionAndRecents();

        List<CategoryExpenseView> expenses = dashboardService.summary(MONTH).expensesByCategory();

        assertEquals(2, expenses.size());
        assertEquals(amount("75.00"), expenses.get(0).percentage());
        assertEquals(amount("25.00"), expenses.get(1).percentage());
    }

    @Test
    void shouldAvoidDivisionByZeroWhenThereIsNoExpense() {
        when(dashboardRepository.totalsBetween(START, END))
                .thenReturn(new DashboardTotals(amount("100.00"), BigDecimal.ZERO));
        when(dashboardRepository.expenseByCategoryBetween(START, END)).thenReturn(List.of(
                new CategoryExpense(CategoryId.generate(), "Estorno", BigDecimal.ZERO)
        ));
        givenEmptyEvolutionAndRecents();

        List<CategoryExpenseView> expenses = dashboardService.summary(MONTH).expensesByCategory();

        assertEquals(1, expenses.size());
        assertEquals(amount("0.00"), expenses.getFirst().percentage());
    }

    @Test
    void shouldFillMissingMonthsWithZerosAndKeepOrder() {
        when(dashboardRepository.totalsBetween(START, END))
                .thenReturn(new DashboardTotals(amount("5000.00"), amount("3760.00")));
        when(dashboardRepository.expenseByCategoryBetween(START, END)).thenReturn(List.of());
        when(dashboardRepository.monthlyTotalsBetween(EVOLUTION_START, EVOLUTION_END)).thenReturn(List.of(
                new MonthlyTotals(YearMonth.of(2026, 7), amount("5000.00"), amount("3100.00")),
                new MonthlyTotals(YearMonth.of(2026, 12), amount("5000.00"), amount("3760.00"))
        ));
        when(dashboardRepository.recentTransactions(DashboardService.RECENT_TRANSACTIONS_LIMIT))
                .thenReturn(List.of());

        List<MonthlyEvolutionView> evolution = dashboardService.summary(MONTH).monthlyEvolution();

        assertEquals(List.of(
                "2026-07", "2026-08", "2026-09", "2026-10", "2026-11", "2026-12"
        ), evolution.stream().map(MonthlyEvolutionView::month).toList());
        assertEquals(amount("1900.00"), evolution.getFirst().balance());
        assertEquals(0, BigDecimal.ZERO.compareTo(evolution.get(1).income()));
        assertEquals(0, BigDecimal.ZERO.compareTo(evolution.get(1).expense()));
        assertEquals(amount("1240.00"), evolution.getLast().balance());
    }

    @Test
    void shouldMapRecentTransactions() {
        RecentTransaction transaction = new RecentTransaction(
                TransactionId.generate(),
                CategoryId.generate(),
                "Alimentação",
                TransactionType.EXPENSE,
                amount("50.00"),
                "BRL",
                "Almoço",
                LocalDate.of(2026, 12, 10),
                LocalDateTime.of(2026, 12, 10, 12, 0),
                LocalDateTime.of(2026, 12, 10, 12, 0)
        );
        when(dashboardRepository.totalsBetween(START, END)).thenReturn(DashboardTotals.zero());
        when(dashboardRepository.expenseByCategoryBetween(START, END)).thenReturn(List.of());
        when(dashboardRepository.monthlyTotalsBetween(EVOLUTION_START, EVOLUTION_END)).thenReturn(List.of());
        when(dashboardRepository.recentTransactions(DashboardService.RECENT_TRANSACTIONS_LIMIT))
                .thenReturn(List.of(transaction));

        List<TransactionView> recent = dashboardService.summary(MONTH).recentTransactions();

        assertEquals(1, recent.size());
        assertEquals("Alimentação", recent.getFirst().categoryName());
        assertEquals("EXPENSE", recent.getFirst().type());
        assertEquals(amount("50.00"), recent.getFirst().amount());
        assertEquals(LocalDate.of(2026, 12, 10), recent.getFirst().transactionDate());
    }
}
