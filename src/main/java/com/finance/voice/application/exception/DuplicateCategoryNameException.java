package com.finance.voice.application.exception;

import com.finance.voice.domain.transaction.TransactionType;

/**
 * Já existe uma categoria com o mesmo nome (sem diferenciar maiúsculas) e tipo.
 */
public class DuplicateCategoryNameException extends ConflictException {

    public DuplicateCategoryNameException(String name, TransactionType type) {
        super("Já existe uma categoria do tipo " + type.getCode() + " com o nome '" + name + "'");
    }
}
