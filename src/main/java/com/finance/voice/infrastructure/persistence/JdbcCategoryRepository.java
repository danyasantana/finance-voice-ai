package com.finance.voice.infrastructure.persistence;

import com.finance.voice.application.exception.ConflictException;
import com.finance.voice.application.exception.DuplicateCategoryNameException;
import com.finance.voice.domain.category.Category;
import com.finance.voice.domain.category.CategoryRepository;
import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.transaction.TransactionType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador JDBC legado.
 *
 * <p>Mantido temporariamente como rollback: só é ativado com
 * {@code app.persistence=jdbc}. O adaptador padrão é o JPA.</p>
 */
@Deprecated(forRemoval = true)
@Repository
@ConditionalOnProperty(name = "app.persistence", havingValue = "jdbc")
public class JdbcCategoryRepository implements CategoryRepository {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Category> rowMapper = (rs, rowNum) -> {
        CategoryId id = CategoryId.of(rs.getObject("id", UUID.class));
        String name = rs.getString("name");
        TransactionType type = TransactionType.fromCode(rs.getString("type"));
        return Category.withId(id, name, type);
    };

    public JdbcCategoryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Category save(Category category) {
        String sql = """
                INSERT INTO categories (id, name, type)
                VALUES (?, ?, ?)
                ON CONFLICT (id) DO UPDATE SET
                    name = EXCLUDED.name,
                    type = EXCLUDED.type
                """;

        try {
            jdbcTemplate.update(sql,
                    category.getId().value(),
                    category.getName(),
                    category.getType().getCode()
            );
        } catch (DuplicateKeyException e) {
            throw new DuplicateCategoryNameException(category.getName(), category.getType());
        }

        return category;
    }

    @Override
    public Optional<Category> findById(CategoryId id) {
        String sql = "SELECT * FROM categories WHERE id = ?";
        List<Category> results = jdbcTemplate.query(sql, rowMapper, id.value());
        return results.stream().findFirst();
    }

    @Override
    public Optional<Category> findByNameIgnoreCaseAndType(String name, TransactionType type) {
        String sql = "SELECT * FROM categories WHERE lower(name) = ? AND type = ? ORDER BY name";
        List<Category> results = jdbcTemplate.query(sql, rowMapper, name.toLowerCase(Locale.ROOT), type.getCode());
        return results.stream().findFirst();
    }

    @Override
    public List<Category> findAll() {
        String sql = "SELECT * FROM categories ORDER BY name";
        return jdbcTemplate.query(sql, rowMapper);
    }

    @Override
    public List<Category> findByType(TransactionType type) {
        String sql = "SELECT * FROM categories WHERE type = ? ORDER BY name";
        return jdbcTemplate.query(sql, rowMapper, type.getCode());
    }

    @Override
    public void deleteById(CategoryId id) {
        String sql = "DELETE FROM categories WHERE id = ?";
        try {
            jdbcTemplate.update(sql, id.value());
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("Categoria em uso e não pode ser excluída");
        }
    }

    @Override
    public boolean existsById(CategoryId id) {
        String sql = "SELECT COUNT(*) FROM categories WHERE id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, id.value());
        return count != null && count > 0;
    }
}
