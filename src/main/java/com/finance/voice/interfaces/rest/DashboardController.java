package com.finance.voice.interfaces.rest;

import com.finance.voice.application.dashboard.DashboardService;
import com.finance.voice.interfaces.rest.dto.DashboardSummaryResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /**
     * Resumo do dashboard. Sem {@code month}, usa o mês atual.
     */
    @GetMapping("/summary")
    public ResponseEntity<DashboardSummaryResponse> summary(
            @RequestParam(name = "month", required = false) String month) {

        return ResponseEntity.ok(DashboardSummaryResponse.from(
                dashboardService.summary(parseMonth(month))));
    }

    private YearMonth parseMonth(String value) {
        if (value == null || value.isBlank()) {
            return YearMonth.now();
        }
        try {
            return YearMonth.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Mês inválido em 'month': " + value + " (use AAAA-MM)");
        }
    }
}
