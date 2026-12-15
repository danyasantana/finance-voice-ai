package com.finance.voice.infrastructure.persistence.jpa;

import com.finance.voice.domain.transaction.TransactionType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * Entidade JPA de categoria. Vive somente na infraestrutura; o domínio continua
 * usando {@link com.finance.voice.domain.category.Category}.
 */
@Entity
@Table(name = "categories")
public class CategoryJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false, length = 255)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionType type;

    protected CategoryJpaEntity() {
        // exigido pelo Hibernate
    }

    CategoryJpaEntity(UUID id, String name, TransactionType type) {
        this.id = id;
        this.name = name;
        this.type = type;
    }

    void update(String name, TransactionType type) {
        this.name = name;
        this.type = type;
    }

    UUID getId() {
        return id;
    }

    String getName() {
        return name;
    }

    TransactionType getType() {
        return type;
    }
}
