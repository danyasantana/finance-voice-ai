package com.finance.voice.interfaces.rest.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TransactionRequest(
        @NotBlank(message = "tipo é obrigatório")
        String type,

        @NotNull(message = "valor é obrigatório")
        @DecimalMin(value = "0.0", inclusive = false, message = "valor deve ser positivo")
        BigDecimal amount,

        String description,

        String categoryId,

        String categoryName,

        LocalDate transactionDate
) {
}
