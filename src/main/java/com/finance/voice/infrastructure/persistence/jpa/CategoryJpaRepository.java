package com.finance.voice.infrastructure.persistence.jpa;

import com.finance.voice.domain.transaction.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryJpaRepository extends JpaRepository<CategoryJpaEntity, UUID> {

    Optional<CategoryJpaEntity> findFirstByNameIgnoreCaseAndType(String name, TransactionType type);

    List<CategoryJpaEntity> findAllByOrderByNameAsc();

    List<CategoryJpaEntity> findByTypeOrderByNameAsc(TransactionType type);
}
