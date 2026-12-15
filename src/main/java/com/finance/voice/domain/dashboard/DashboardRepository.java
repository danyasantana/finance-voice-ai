package com.finance.voice.domain.dashboard;

import java.time.LocalDate;
import java.util.List;

/**
 * Porta de leitura do dashboard.
 *
 * <p>Todas as operações são projeções agregadas: nada de carregar transações
 * para somar em memória (regra 5 de {@code docs/architecture.md}).</p>
 */
public interface DashboardRepository {

    /**
     * Totais de receitas e despesas no intervalo (inclusivo).
     */
    DashboardTotals totalsBetween(LocalDate startInclusive, LocalDate endInclusive);

    /**
     * Totais de receitas e despesas de toda a base.
     */
    DashboardTotals overallTotals();

    /**
     * Despesas agrupadas por categoria no intervalo (inclusivo), da maior para a menor.
     */
    List<CategoryExpense> expenseByCategoryBetween(LocalDate startInclusive, LocalDate endInclusive);

    /**
     * Totais por mês no intervalo {@code [startInclusive, endExclusive)}.
     * Meses sem movimento não aparecem; quem consome preenche as lacunas.
     */
    List<MonthlyTotals> monthlyTotalsBetween(LocalDate startInclusive, LocalDate endExclusive);

    /**
     * Últimas transações, da mais recente para a mais antiga.
     */
    List<RecentTransaction> recentTransactions(int limit);
}
