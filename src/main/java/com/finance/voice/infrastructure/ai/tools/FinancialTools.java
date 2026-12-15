package com.finance.voice.infrastructure.ai.tools;

import com.finance.voice.domain.assistant.TransactionProposal;
import com.finance.voice.domain.dashboard.CategoryExpense;
import com.finance.voice.domain.dashboard.DashboardRepository;
import com.finance.voice.domain.dashboard.DashboardTotals;
import com.finance.voice.domain.transaction.Transaction;
import com.finance.voice.domain.transaction.TransactionRepository;
import com.finance.voice.domain.transaction.TransactionType;
import com.finance.voice.infrastructure.ai.ProposalCollector;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Ferramentas expostas ao modelo.
 *
 * <p>Nenhuma ferramenta persiste uma transação: {@code proposeTransaction} só
 * registra uma proposta em memória, que a aplicação transforma em ação pendente
 * e executa apenas após confirmação explícita.</p>
 */
@Component
public class FinancialTools {

    private static final DateTimeFormatter BR_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final TransactionRepository transactionRepository;
    private final DashboardRepository dashboardRepository;
    private final ProposalCollector proposalCollector;

    public FinancialTools(
            TransactionRepository transactionRepository,
            DashboardRepository dashboardRepository,
            ProposalCollector proposalCollector) {
        this.transactionRepository = transactionRepository;
        this.dashboardRepository = dashboardRepository;
        this.proposalCollector = proposalCollector;
    }

    @Tool(description = """
            Propõe registrar uma transação financeira (receita ou despesa).
            NÃO executa o registro: a transação só é persistida depois que o usuário confirmar.
            """)
    public String proposeTransaction(
            @ToolParam(description = "Tipo da transação: INCOME para receita, EXPENSE para despesa") String type,
            @ToolParam(description = "Valor da transação em reais") BigDecimal amount,
            @ToolParam(description = "Descrição da transação") String description,
            @ToolParam(description = "Nome da categoria (ex: Alimentação, Transporte, Salário)") String categoryName,
            @ToolParam(description = "Data no formato AAAA-MM-DD; use null para hoje", required = false)
            String transactionDate,
            ToolContext toolContext) {

        try {
            TransactionType transactionType = TransactionType.fromCode(type);
            LocalDate date = parseDate(transactionDate);
            TransactionProposal proposal = new TransactionProposal(
                    transactionType, amount, description, categoryName, date);

            Object session = toolContext.getContext().get("sessionId");
            if (!(session instanceof String sessionId) || sessionId.isBlank()) {
                return "Não foi possível vincular a proposta à conversa. Peça ao usuário para tentar novamente.";
            }

            proposalCollector.capture(sessionId, proposal);
            return "Proposta criada e aguardando confirmação. "
                    + "Não diga que a transação foi registrada; peça ao usuário para confirmar.";
        } catch (RuntimeException e) {
            return "Não foi possível propor a transação: " + e.getMessage();
        }
    }

    @Tool(description = "Consulta o saldo total (receitas - despesas)")
    public String checkBalance() {
        DashboardTotals totals = dashboardRepository.overallTotals();

        return String.format("Saldo atual: R$ %s\nReceitas: R$ %s\nDespesas: R$ %s",
                totals.balance().toPlainString(),
                totals.income().toPlainString(),
                totals.expense().toPlainString());
    }

    @Tool(description = "Lista transações por período (data inicial e final no formato AAAA-MM-DD)")
    public String listTransactions(
            @ToolParam(description = "Data inicial no formato AAAA-MM-DD") String startDate,
            @ToolParam(description = "Data final no formato AAAA-MM-DD") String endDate) {

        LocalDate start = LocalDate.parse(startDate);
        LocalDate end = LocalDate.parse(endDate);

        List<Transaction> transactions = transactionRepository.findByTransactionDateBetween(start, end);

        if (transactions.isEmpty()) {
            return "Nenhuma transação encontrada no período informado.";
        }

        String result = transactions.stream()
                .map(t -> String.format("- %s: R$ %s (%s) - %s",
                        t.getTransactionDate().format(BR_DATE),
                        t.getMoney().amount().toPlainString(),
                        t.getType().getDescription(),
                        t.getDescription() != null ? t.getDescription() : "Sem descrição"))
                .collect(Collectors.joining("\n"));

        return String.format("Transações no período %s a %s:\n%s", startDate, endDate, result);
    }

    @Tool(description = "Retorna resumo mensal de gastos por categoria")
    public String getMonthlySummary(
            @ToolParam(description = "Mês no formato AAAA-MM (ex: 2024-01)") String month) {

        YearMonth yearMonth;
        try {
            yearMonth = YearMonth.parse(month);
        } catch (DateTimeParseException e) {
            return "Mês inválido. Use o formato AAAA-MM.";
        }

        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();

        List<Transaction> transactions = transactionRepository.findByTransactionDateBetween(start, end);
        if (transactions.isEmpty()) {
            return "Nenhuma transação encontrada no mês informado.";
        }

        DashboardTotals totals = dashboardRepository.totalsBetween(start, end);
        List<CategoryExpense> expenses = dashboardRepository.expenseByCategoryBetween(start, end);

        String expensesByCategory = expenses.stream()
                .map(expense -> String.format("- %s: R$ %s",
                        expense.categoryName(), expense.total().toPlainString()))
                .collect(Collectors.joining("\n"));

        return String.format("Resumo financeiro de %s:\n\nReceitas: R$ %s\nDespesas: R$ %s\nSaldo: R$ %s\n\nDespesas por categoria:\n%s",
                yearMonth,
                totals.income().toPlainString(),
                totals.expense().toPlainString(),
                totals.balance().toPlainString(),
                expensesByCategory.isEmpty() ? "Nenhuma despesa registrada" : expensesByCategory);
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank() || "null".equalsIgnoreCase(value)) {
            return LocalDate.now();
        }
        return LocalDate.parse(value.trim());
    }
}
