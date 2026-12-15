package com.finance.voice.domain.report;

import com.finance.voice.domain.dashboard.MonthlyTotals;
import com.finance.voice.domain.transaction.TransactionType;

import java.time.LocalDate;
import java.util.List;

/**
 * Porta de leitura dos relatórios. Sempre projeções SQL, nunca agregação em memória.
 */
public interface ReportRepository {

    /**
     * Totais por mês no intervalo {@code [startInclusive, endExclusive)}.
     * Meses sem movimento não aparecem; quem consome preenche as lacunas.
     */
    List<MonthlyTotals> monthlyTotalsBetween(LocalDate startInclusive, LocalDate endExclusive);

    /**
     * Totais por categoria de um tipo no intervalo (inclusivo), do maior para o menor.
     */
    List<CategoryTotal> totalsByCategoryBetween(
            LocalDate startInclusive, LocalDate endInclusive, TransactionType type);
}
