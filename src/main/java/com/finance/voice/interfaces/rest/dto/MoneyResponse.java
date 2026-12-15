package com.finance.voice.interfaces.rest.dto;

import java.math.BigDecimal;

public record MoneyResponse(BigDecimal amount, String currency) {
}
