package com.finance.voice.infrastructure.persistence;

import com.finance.voice.domain.dashboard.CategoryExpense;
import com.finance.voice.domain.dashboard.DashboardRepository;
import com.finance.voice.domain.dashboard.DashboardTotals;
import com.finance.voice.domain.dashboard.MonthlyTotals;
import com.finance.voice.domain.dashboard.RecentTransaction;
import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.shared.TransactionId;
import com.finance.voice.domain.transaction.TransactionType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Adaptador de leitura do dashboard com projeções SQL.
 *
 * <p>Usa {@link JdbcTemplate} de propósito: agregações e séries mensais são mais
 * claras e eficientes em SQL do que em memória (regra 5 da arquitetura).</p>
 */
@Repository
public class JdbcDashboardRepository implements DashboardRepository {

    private final JdbcTemplate jdbc;

    public JdbcDashboardRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public DashboardTotals totalsBetween(LocalDate startInclusive, LocalDate endInclusive) {
        String sql = """
                SELECT COALESCE(SUM(amount) FILTER (WHERE type = 'INCOME'), 0)  AS income,
                       COALESCE(SUM(amount) FILTER (WHERE type = 'EXPENSE'), 0) AS expense
                FROM transactions
                WHERE transaction_date BETWEEN ? AND ?
                """;

        return jdbc.queryForObject(sql,
                (rs, rowNum) -> new DashboardTotals(
                        rs.getBigDecimal("income"),
                        rs.getBigDecimal("expense")),
                startInclusive, endInclusive);
    }

    @Override
    public DashboardTotals overallTotals() {
        String sql = """
                SELECT COALESCE(SUM(amount) FILTER (WHERE type = 'INCOME'), 0)  AS income,
                       COALESCE(SUM(amount) FILTER (WHERE type = 'EXPENSE'), 0) AS expense
                FROM transactions
                """;

        return jdbc.queryForObject(sql,
                (rs, rowNum) -> new DashboardTotals(
                        rs.getBigDecimal("income"),
                        rs.getBigDecimal("expense")));
    }

    @Override
    public List<CategoryExpense> expenseByCategoryBetween(LocalDate startInclusive, LocalDate endInclusive) {
        String sql = """
                SELECT c.id           AS category_id,
                       c.name         AS category_name,
                       SUM(t.amount)  AS total
                FROM transactions t
                JOIN categories c ON c.id = t.category_id
                WHERE t.type = 'EXPENSE'
                  AND t.transaction_date BETWEEN ? AND ?
                GROUP BY c.id, c.name
                ORDER BY total DESC, c.name ASC
                """;

        return jdbc.query(sql,
                (rs, rowNum) -> new CategoryExpense(
                        CategoryId.of(rs.getObject("category_id", java.util.UUID.class)),
                        rs.getString("category_name"),
                        rs.getBigDecimal("total")),
                startInclusive, endInclusive);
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
    public List<RecentTransaction> recentTransactions(int limit) {
        String sql = """
                SELECT t.id,
                       t.category_id,
                       COALESCE(c.name, 'Categoria Desconhecida') AS category_name,
                       t.type,
                       t.amount,
                       t.currency,
                       t.description,
                       t.transaction_date,
                       t.created_at,
                       t.updated_at
                FROM transactions t
                LEFT JOIN categories c ON c.id = t.category_id
                ORDER BY t.transaction_date DESC, t.created_at DESC
                LIMIT ?
                """;

        return jdbc.query(sql,
                (rs, rowNum) -> new RecentTransaction(
                        TransactionId.of(rs.getObject("id", java.util.UUID.class)),
                        CategoryId.of(rs.getObject("category_id", java.util.UUID.class)),
                        rs.getString("category_name"),
                        TransactionType.fromCode(rs.getString("type")),
                        rs.getBigDecimal("amount"),
                        rs.getString("currency"),
                        rs.getString("description"),
                        rs.getDate("transaction_date").toLocalDate(),
                        rs.getTimestamp("created_at").toLocalDateTime(),
                        rs.getTimestamp("updated_at").toLocalDateTime()),
                limit);
    }
}
