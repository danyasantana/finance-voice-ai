package com.finance.voice.infrastructure.persistence;

import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.shared.Currency;
import com.finance.voice.domain.shared.Money;
import com.finance.voice.domain.shared.PageResult;
import com.finance.voice.domain.shared.TransactionId;
import com.finance.voice.domain.transaction.Transaction;
import com.finance.voice.domain.transaction.TransactionFilter;
import com.finance.voice.domain.transaction.TransactionRepository;
import com.finance.voice.domain.transaction.TransactionType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Deprecated(forRemoval = true)
@Repository
@ConditionalOnProperty(name = "app.persistence", havingValue = "jdbc")
public class JdbcTransactionRepository implements TransactionRepository {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Transaction> rowMapper = (rs, rowNum) -> {
        TransactionId id = TransactionId.of(rs.getObject("id", UUID.class));
        CategoryId categoryId = CategoryId.of(rs.getObject("category_id", UUID.class));
        TransactionType type = TransactionType.fromCode(rs.getString("type"));
        BigDecimal amount = rs.getBigDecimal("amount");
        Currency currency = Currency.fromCode(rs.getString("currency"));
        String description = rs.getString("description");
        LocalDate transactionDate = rs.getObject("transaction_date", LocalDate.class);
        LocalDateTime createdAt = rs.getTimestamp("created_at").toLocalDateTime();
        LocalDateTime updatedAt = rs.getTimestamp("updated_at").toLocalDateTime();

        Money money = new Money(amount, currency);
        return Transaction.withId(id, categoryId, type, money, description, transactionDate, createdAt, updatedAt);
    };

    public JdbcTransactionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Transaction insert(Transaction transaction) {
        String sql = """
                INSERT INTO transactions
                    (id, category_id, type, amount, currency, description, transaction_date, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(sql,
                transaction.getId().value(),
                transaction.getCategoryId().value(),
                transaction.getType().getCode(),
                transaction.getMoney().amount(),
                transaction.getMoney().currency().getCode(),
                transaction.getDescription(),
                transaction.getTransactionDate(),
                transaction.getCreatedAt(),
                transaction.getUpdatedAt()
        );

        return transaction;
    }

    @Override
    public Transaction update(Transaction transaction) {
        String sql = """
                UPDATE transactions SET
                    category_id = ?,
                    type = ?,
                    amount = ?,
                    currency = ?,
                    description = ?,
                    transaction_date = ?,
                    updated_at = ?
                WHERE id = ?
                """;

        jdbcTemplate.update(sql,
                transaction.getCategoryId().value(),
                transaction.getType().getCode(),
                transaction.getMoney().amount(),
                transaction.getMoney().currency().getCode(),
                transaction.getDescription(),
                transaction.getTransactionDate(),
                transaction.getUpdatedAt(),
                transaction.getId().value()
        );

        return transaction;
    }

    @Override
    public Optional<Transaction> findById(TransactionId id) {
        String sql = "SELECT * FROM transactions WHERE id = ?";
        List<Transaction> results = jdbcTemplate.query(sql, rowMapper, id.value());
        return results.stream().findFirst();
    }

    @Override
    public List<Transaction> findAll() {
        String sql = "SELECT * FROM transactions ORDER BY transaction_date DESC, created_at DESC";
        return jdbcTemplate.query(sql, rowMapper);
    }

    @Override
    public List<Transaction> findByTransactionDateBetween(LocalDate start, LocalDate end) {
        String sql = """
                SELECT * FROM transactions
                WHERE transaction_date BETWEEN ? AND ?
                ORDER BY transaction_date DESC, created_at DESC
                """;
        return jdbcTemplate.query(sql, rowMapper, start, end);
    }

    @Override
    public PageResult<Transaction> search(TransactionFilter filter, int page, int size) {
        SqlQuery query = buildQuery(filter, false);

        List<Object> params = new ArrayList<>(query.params());
        params.add(size);
        params.add((long) page * size);

        List<Transaction> content = jdbcTemplate.query(
                query.sql() + " LIMIT ? OFFSET ?", rowMapper, params.toArray());

        return PageResult.of(content, page, size, count(filter));
    }

    @Override
    public List<Transaction> searchAll(TransactionFilter filter) {
        SqlQuery query = buildQuery(filter, false);
        return jdbcTemplate.query(query.sql(), rowMapper, query.params().toArray());
    }

    @Override
    public long countByCategoryId(CategoryId categoryId) {
        String sql = "SELECT COUNT(*) FROM transactions WHERE category_id = ?";
        Long count = jdbcTemplate.queryForObject(sql, Long.class, categoryId.value());
        return count == null ? 0L : count;
    }

    @Override
    public void deleteById(TransactionId id) {
        String sql = "DELETE FROM transactions WHERE id = ?";
        jdbcTemplate.update(sql, id.value());
    }

    @Override
    public boolean existsById(TransactionId id) {
        String sql = "SELECT COUNT(*) FROM transactions WHERE id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, id.value());
        return count != null && count > 0;
    }

    private long count(TransactionFilter filter) {
        SqlQuery query = buildQuery(filter, true);
        Long total = jdbcTemplate.queryForObject(query.sql(), Long.class, query.params().toArray());
        return total == null ? 0L : total;
    }

    private SqlQuery buildQuery(TransactionFilter filter, boolean count) {
        StringBuilder sql = new StringBuilder(count
                ? "SELECT COUNT(*) FROM transactions t"
                : "SELECT t.* FROM transactions t");
        List<Object> params = new ArrayList<>();
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");

        if (filter.query() != null) {
            sql.append(" JOIN categories c ON c.id = t.category_id");
            where.append(" AND (t.description ILIKE ? OR c.name ILIKE ?)");
            String like = "%" + filter.query() + "%";
            params.add(like);
            params.add(like);
        }
        if (filter.from() != null) {
            where.append(" AND t.transaction_date >= ?");
            params.add(filter.from());
        }
        if (filter.to() != null) {
            where.append(" AND t.transaction_date <= ?");
            params.add(filter.to());
        }
        if (filter.type() != null) {
            where.append(" AND t.type = ?");
            params.add(filter.type().getCode());
        }
        if (filter.categoryId() != null) {
            where.append(" AND t.category_id = ?");
            params.add(filter.categoryId().value());
        }

        sql.append(where);
        if (!count) {
            sql.append(" ORDER BY t.transaction_date DESC, t.created_at DESC");
        }

        return new SqlQuery(sql.toString(), params);
    }

    private record SqlQuery(String sql, List<Object> params) {
    }
}
