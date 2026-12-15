package com.finance.voice.infrastructure.persistence.jpa;

import com.finance.voice.domain.transaction.TransactionFilter;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Traduz o filtro de domínio para a Criteria API do JPA.
 */
final class TransactionSpecifications {

    private TransactionSpecifications() {
    }

    static Specification<TransactionJpaEntity> from(TransactionFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filter.query() != null) {
                String like = "%" + filter.query() + "%";
                Join<TransactionJpaEntity, CategoryJpaEntity> category = root.join("category", JoinType.INNER);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("description").as(String.class)), like),
                        cb.like(cb.lower(category.get("name").as(String.class)), like)
                ));
            }
            if (filter.from() != null) {
                predicates.add(cb.greaterThanOrEqualTo(
                        root.get("transactionDate").as(LocalDate.class), filter.from()));
            }
            if (filter.to() != null) {
                predicates.add(cb.lessThanOrEqualTo(
                        root.get("transactionDate").as(LocalDate.class), filter.to()));
            }
            if (filter.type() != null) {
                predicates.add(cb.equal(root.get("type"), filter.type()));
            }
            if (filter.categoryId() != null) {
                predicates.add(cb.equal(root.get("categoryId"), filter.categoryId().value()));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
