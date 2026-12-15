package com.finance.voice.interfaces.rest;

import com.finance.voice.application.report.ReportService;
import com.finance.voice.domain.transaction.TransactionType;
import com.finance.voice.interfaces.rest.dto.CategoryReportResponse;
import com.finance.voice.interfaces.rest.dto.MonthlyReportResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private static final int DEFAULT_MONTHS = 6;

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    /**
     * Relatório mensal. Sem {@code from}/{@code to}, cobre os últimos 6 meses.
     */
    @GetMapping("/monthly")
    public ResponseEntity<MonthlyReportResponse> monthly(
            @RequestParam(name = "from", required = false) String from,
            @RequestParam(name = "to", required = false) String to) {

        LocalDate resolvedTo = parseDate(to, "to", LocalDate.now());
        LocalDate resolvedFrom = parseDate(from, "from",
                YearMonth.from(resolvedTo).minusMonths(DEFAULT_MONTHS - 1L).atDay(1));

        return ResponseEntity.ok(MonthlyReportResponse.from(
                reportService.monthly(resolvedFrom, resolvedTo)));
    }

    /**
     * Relatório por categoria. Sem {@code type}, considera despesas.
     */
    @GetMapping("/by-category")
    public ResponseEntity<CategoryReportResponse> byCategory(
            @RequestParam(name = "from", required = false) String from,
            @RequestParam(name = "to", required = false) String to,
            @RequestParam(name = "type", required = false) String type) {

        LocalDate resolvedTo = parseDate(to, "to", LocalDate.now());
        LocalDate resolvedFrom = parseDate(from, "from",
                YearMonth.from(resolvedTo).minusMonths(DEFAULT_MONTHS - 1L).atDay(1));

        return ResponseEntity.ok(CategoryReportResponse.from(
                reportService.byCategory(resolvedFrom, resolvedTo, parseType(type))));
    }

    private TransactionType parseType(String value) {
        if (value == null || value.isBlank()) {
            return TransactionType.EXPENSE;
        }
        return TransactionType.fromCode(value.trim());
    }

    private LocalDate parseDate(String value, String field, LocalDate defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Data inválida em '" + field + "': " + value);
        }
    }
}
