package com.finance.voice.infrastructure.persistence;

import com.finance.voice.domain.dashboard.MonthlyTotals;
import com.finance.voice.domain.report.CategoryTotal;
import com.finance.voice.domain.report.ReportRepository;
import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.transaction.TransactionType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

/**
 * Adaptador de relatórios com projeções SQL.
 */
@Repository
public class JdbcReportRepository implements ReportRepository {

    private final JdbcTemplate jdbc;

    public JdbcReportRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<MonthlyTotals> monthlyTotalsBetween(LocalDate startInclusive, LocalDate endExclusive) {
        String sql = """
                SELECT date_trunc('month', transaction_date)::date             AS month_start,
                       COALESCE(SUM(amount) FILTER (WHERE type = 'INCOME'), 0)  AS income,
                       COALESCE(SUM(amount) FILTER (WHERE type = 'EXPENSE'), 0) AS expense
                FROM transactions
                WHERE transaction_date >= ?
                  AND transaction_date < ?
                GROUP BY month_start
                ORDER BY month_start
                """;

        return jdbc.query(sql,
                (rs, rowNum) -> new MonthlyTotals(
                        YearMonth.from(rs.getDate("month_start").toLocalDate()),
                        rs.getBigDecimal("income"),
                        rs.getBigDecimal("expense")),
                startInclusive, endExclusive);
    }

    @Override
    public List<CategoryTotal> totalsByCategoryBetween(
            LocalDate startInclusive, LocalDate endInclusive, TransactionType type) {
        String sql = """
                SELECT c.id           AS category_id,
                       c.name         AS category_name,
                       SUM(t.amount)  AS total,
                       COUNT(*)       AS transaction_count
                FROM transactions t
                JOIN categories c ON c.id = t.category_id
                WHERE t.type = ?
                  AND t.transaction_date BETWEEN ? AND ?
                GROUP BY c.id, c.name
                ORDER BY total DESC, c.name ASC
                """;

        return jdbc.query(sql,
                (rs, rowNum) -> new CategoryTotal(
                        CategoryId.of(rs.getObject("category_id", UUID.class)),
                        rs.getString("category_name"),
                        rs.getBigDecimal("total"),
                        rs.getLong("transaction_count")),
                type.getCode(), startInclusive, endInclusive);
    }
}
