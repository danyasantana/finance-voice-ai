package com.finance.voice.application.report;

import com.finance.voice.application.shared.Percentage;
import com.finance.voice.domain.dashboard.MonthlyTotals;
import com.finance.voice.domain.report.CategoryTotal;
import com.finance.voice.domain.report.ReportRepository;
import com.finance.voice.domain.transaction.TransactionType;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Casos de uso de relatórios: série mensal e totais por categoria.
 */
@Service
public class ReportService {

    public static final int MAX_MONTHS = 24;

    private final ReportRepository reportRepository;

    public ReportService(ReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    public MonthlyReportView monthly(LocalDate from, LocalDate to) {
        validateRange(from, to);

        YearMonth first = YearMonth.from(from);
        YearMonth last = YearMonth.from(to);
        long monthCount = ChronoUnit.MONTHS.between(first, last) + 1;
        if (monthCount > MAX_MONTHS) {
            throw new IllegalArgumentException("Período máximo de " + MAX_MONTHS + " meses");
        }

        Map<YearMonth, MonthlyTotals> totals = reportRepository
                .monthlyTotalsBetween(from, to.plusDays(1))
                .stream()
                .collect(Collectors.toMap(MonthlyTotals::month, Function.identity()));

        List<MonthlyReportView.Month> months = IntStream.range(0, (int) monthCount)
                .mapToObj(index -> first.plusMonths(index))
                .map(month -> {
                    MonthlyTotals monthTotals = totals.get(month);
                    BigDecimal income = monthTotals == null ? BigDecimal.ZERO : monthTotals.income();
                    BigDecimal expense = monthTotals == null ? BigDecimal.ZERO : monthTotals.expense();
                    return new MonthlyReportView.Month(
                            month.toString(), income, expense, income.subtract(expense));
                })
                .toList();

        BigDecimal totalIncome = months.stream()
                .map(MonthlyReportView.Month::income)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalExpense = months.stream()
                .map(MonthlyReportView.Month::expense)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new MonthlyReportView(from, to, totalIncome, totalExpense,
                totalIncome.subtract(totalExpense), months);
    }

    public CategoryReportView byCategory(LocalDate from, LocalDate to, TransactionType type) {
        validateRange(from, to);

        List<CategoryTotal> totals = reportRepository.totalsByCategoryBetween(from, to, type);
        BigDecimal total = totals.stream()
                .map(CategoryTotal::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<CategoryReportView.Category> categories = totals.stream()
                .map(category -> new CategoryReportView.Category(
                        category.categoryId().toString(),
                        category.categoryName(),
                        category.total(),
                        Percentage.of(category.total(), total),
                        category.transactionCount()))
                .toList();

        return new CategoryReportView(from, to, type.getCode(), total, categories);
    }

    private void validateRange(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("Período é obrigatório (from e to)");
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("Data inicial não pode ser posterior à data final");
        }
    }
}
