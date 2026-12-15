package com.finance.voice.application.report;

import com.finance.voice.domain.dashboard.MonthlyTotals;
import com.finance.voice.domain.report.CategoryTotal;
import com.finance.voice.domain.report.ReportRepository;
import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.transaction.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    private static final LocalDate FROM = LocalDate.of(2026, 1, 1);
    private static final LocalDate TO = LocalDate.of(2026, 3, 31);

    @Mock
    private ReportRepository reportRepository;

    @InjectMocks
    private ReportService reportService;

    private static BigDecimal amount(String value) {
        return new BigDecimal(value);
    }

    @Test
    void shouldBuildMonthlySeriesFillingGaps() {
        when(reportRepository.monthlyTotalsBetween(FROM, TO.plusDays(1))).thenReturn(List.of(
                new MonthlyTotals(YearMonth.of(2026, 1), amount("1000.00"), amount("400.00")),
                new MonthlyTotals(YearMonth.of(2026, 3), amount("2000.00"), amount("600.00"))
        ));

        MonthlyReportView view = reportService.monthly(FROM, TO);

        assertEquals(List.of("2026-01", "2026-02", "2026-03"),
                view.months().stream().map(MonthlyReportView.Month::month).toList());
        assertEquals(0, BigDecimal.ZERO.compareTo(view.months().get(1).income()));
        assertEquals(0, BigDecimal.ZERO.compareTo(view.months().get(1).expense()));
        assertEquals(amount("3000.00"), view.totalIncome());
        assertEquals(amount("1000.00"), view.totalExpense());
        assertEquals(amount("2000.00"), view.totalBalance());
        assertEquals(amount("600.00"), view.months().getFirst().balance());
    }

    @Test
    void shouldHandleSingleMonthPeriod() {
        when(reportRepository.monthlyTotalsBetween(FROM, FROM.plusDays(1))).thenReturn(List.of(
                new MonthlyTotals(YearMonth.of(2026, 1), amount("500.00"), BigDecimal.ZERO)
        ));

        MonthlyReportView view = reportService.monthly(FROM, FROM);

        assertEquals(1, view.months().size());
        assertEquals(amount("500.00"), view.totalBalance());
    }

    @Test
    void shouldRejectInvertedPeriod() {
        assertThrows(IllegalArgumentException.class,
                () -> reportService.monthly(TO, FROM));
        assertThrows(IllegalArgumentException.class,
                () -> reportService.byCategory(TO, FROM, TransactionType.EXPENSE));
    }

    @Test
    void shouldRejectPeriodLongerThanMaximum() {
        LocalDate from = LocalDate.of(2024, 1, 1);
        LocalDate to = LocalDate.of(2026, 1, 31);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> reportService.monthly(from, to));

        assertEquals("Período máximo de 24 meses", error.getMessage());
    }

    @Test
    void shouldAggregateCategoriesWithPercentage() {
        when(reportRepository.totalsByCategoryBetween(FROM, TO, TransactionType.EXPENSE)).thenReturn(List.of(
                new CategoryTotal(CategoryId.generate(), "Moradia", amount("750.00"), 3),
                new CategoryTotal(CategoryId.generate(), "Lazer", amount("250.00"), 1)
        ));

        CategoryReportView view = reportService.byCategory(FROM, TO, TransactionType.EXPENSE);

        assertEquals("EXPENSE", view.type());
        assertEquals(amount("1000.00"), view.total());
        assertEquals(2, view.categories().size());
        assertEquals(amount("75.00"), view.categories().get(0).percentage());
        assertEquals(amount("25.00"), view.categories().get(1).percentage());
        assertEquals(3, view.categories().get(0).transactionCount());
    }

    @Test
    void shouldReturnEmptyReportWhenThereIsNoData() {
        when(reportRepository.totalsByCategoryBetween(FROM, TO, TransactionType.INCOME))
                .thenReturn(List.of());

        CategoryReportView view = reportService.byCategory(FROM, TO, TransactionType.INCOME);

        assertTrue(view.categories().isEmpty());
        assertEquals(0, BigDecimal.ZERO.compareTo(view.total()));
    }
}
