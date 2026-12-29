package com.finance.voice.infrastructure.ai.tools;

import com.finance.voice.domain.assistant.TransactionProposal;
import com.finance.voice.domain.dashboard.CategoryExpense;
import com.finance.voice.domain.dashboard.DashboardRepository;
import com.finance.voice.domain.dashboard.DashboardTotals;
import com.finance.voice.domain.shared.CategoryId;
import com.finance.voice.domain.shared.Money;
import com.finance.voice.domain.transaction.Transaction;
import com.finance.voice.domain.transaction.TransactionRepository;
import com.finance.voice.domain.transaction.TransactionType;
import com.finance.voice.infrastructure.ai.ProposalCollector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.model.ToolContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinancialToolsTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private DashboardRepository dashboardRepository;

    private ProposalCollector proposalCollector;
    private FinancialTools financialTools;

    @BeforeEach
    void setUp() {
        proposalCollector = new ProposalCollector();
        financialTools = new FinancialTools(transactionRepository, dashboardRepository, proposalCollector);
    }

    private Transaction createTestTransaction(BigDecimal amount, TransactionType type, String description) {
        return Transaction.create(
                CategoryId.generate(),
                type,
                Money.brl(amount),
                description
        );
    }

    private ToolContext context(String sessionId) {
        return new ToolContext(Map.of("sessionId", sessionId));
    }

    @Test
    void shouldProposeTransactionWithoutPersisting() {
        String result = financialTools.proposeTransaction(
                "EXPENSE",
                new BigDecimal("50.00"),
                "Almoço",
                "Alimentação",
                "2026-08-18",
                context("s1"));

        Optional<TransactionProposal> proposal = proposalCollector.drain("s1");

        assertTrue(result.contains("aguardando confirmação"));
        assertTrue(proposal.isPresent());
        assertEquals(TransactionType.EXPENSE, proposal.get().type());
        assertEquals(new BigDecimal("50.00"), proposal.get().amount());
        assertEquals("Alimentação", proposal.get().categoryName());
        assertEquals(LocalDate.of(2026, 8, 18), proposal.get().transactionDate());
    }

    @Test
    void shouldDefaultProposalDateToToday() {
        financialTools.proposeTransaction(
                "INCOME", new BigDecimal("100.00"), "Freela", "Salário", null, context("s1"));

        assertEquals(LocalDate.now(), proposalCollector.drain("s1").orElseThrow().transactionDate());
    }

    @Test
    void shouldRejectUnknownTransactionType() {
        String result = financialTools.proposeTransaction(
                "OTHER", new BigDecimal("10.00"), "Teste", "Lazer", null, context("s1"));

        assertTrue(result.contains("Não foi possível propor"));
        assertFalse(proposalCollector.drain("s1").isPresent());
    }

    @Test
    void shouldRejectNegativeAmount() {
        String result = financialTools.proposeTransaction(
                "EXPENSE", new BigDecimal("-1.00"), "Teste", "Lazer", null, context("s1"));

        assertTrue(result.contains("Não foi possível propor"));
        assertFalse(proposalCollector.drain("s1").isPresent());
    }

    @Test
    void shouldRejectProposalWithoutSession() {
        String result = financialTools.proposeTransaction(
                "EXPENSE", new BigDecimal("10.00"), "Teste", "Lazer", null,
                new ToolContext(Map.of()));

        assertTrue(result.contains("Não foi possível vincular"));
    }

    @Test
    void shouldDetectMultipleProposalsInSameTurn() {
        ToolContext context = context("s1");

        financialTools.proposeTransaction(
                "EXPENSE", new BigDecimal("50.00"), "Mercado", "Alimentação", "2026-08-18", context);
        financialTools.proposeTransaction(
                "EXPENSE", new BigDecimal("20.00"), "Uber", "Transporte", "2026-08-18", context);

        assertTrue(proposalCollector.hasMultiple("s1"));
        assertTrue(proposalCollector.drain("s1").isEmpty());

        proposalCollector.discard("s1");
        assertFalse(proposalCollector.hasMultiple("s1"));
    }

    @Test
    void shouldCheckBalanceUsingDashboardTotals() {
        when(dashboardRepository.overallTotals())
                .thenReturn(new DashboardTotals(new BigDecimal("1000"), new BigDecimal("500")));

        String result = financialTools.checkBalance();

        assertTrue(result.contains("Saldo atual: R$ 500"));
        assertTrue(result.contains("Receitas: R$ 1000"));
        assertTrue(result.contains("Despesas: R$ 500"));
    }

    @Test
    void shouldListTransactions() {
        Transaction transaction = createTestTransaction(new BigDecimal("100"), TransactionType.EXPENSE, "Café");
        when(transactionRepository.findByTransactionDateBetween(any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(transaction));

        String result = financialTools.listTransactions("2024-01-01", "2024-01-31");

        assertTrue(result.contains("Transações no período"));
        assertTrue(result.contains("Café"));
    }

    @Test
    void shouldReturnEmptyMessageWhenNoTransactions() {
        when(transactionRepository.findByTransactionDateBetween(any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of());

        String result = financialTools.listTransactions("2024-01-01", "2024-01-31");

        assertTrue(result.contains("Nenhuma transação encontrada"));
    }

    @Test
    void shouldGetMonthlySummary() {
        LocalDate start = LocalDate.of(2024, 1, 1);
        LocalDate end = LocalDate.of(2024, 1, 31);
        when(transactionRepository.findByTransactionDateBetween(start, end))
                .thenReturn(List.of(createTestTransaction(
                        new BigDecimal("100"), TransactionType.EXPENSE, "Aluguel")));
        when(dashboardRepository.totalsBetween(start, end))
                .thenReturn(new DashboardTotals(new BigDecimal("5000"), new BigDecimal("1000")));
        when(dashboardRepository.expenseByCategoryBetween(start, end))
                .thenReturn(List.of(new CategoryExpense(
                        CategoryId.generate(), "Moradia", new BigDecimal("1000"))));

        String result = financialTools.getMonthlySummary("2024-01");

        assertTrue(result.contains("Resumo financeiro de 2024-01"));
        assertTrue(result.contains("Receitas: R$ 5000"));
        assertTrue(result.contains("Despesas: R$ 1000"));
        assertTrue(result.contains("Moradia: R$ 1000"));
    }

    @Test
    void shouldRejectInvalidMonth() {
        String result = financialTools.getMonthlySummary("2024-13");

        assertTrue(result.contains("Mês inválido"));
    }
}
