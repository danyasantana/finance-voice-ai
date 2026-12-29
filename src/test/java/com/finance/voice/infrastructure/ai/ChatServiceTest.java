package com.finance.voice.infrastructure.ai;

import com.finance.voice.application.assistant.AiChatReply;
import com.finance.voice.domain.assistant.TransactionProposal;
import com.finance.voice.domain.transaction.TransactionType;
import com.finance.voice.infrastructure.ai.tools.FinancialTools;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private ChatClient.Builder chatClientBuilder;

    @Mock
    private ChatClient chatClient;

    @Mock
    private ChatClient.ChatClientRequestSpec requestSpec;

    @Mock
    private ChatClient.CallResponseSpec responseSpec;

    @Mock
    private FinancialTools financialTools;

    private ProposalCollector proposalCollector;
    private ChatService chatService;

    @BeforeEach
    void setUp() {
        when(chatClientBuilder.defaultTools(any(Object[].class))).thenReturn(chatClientBuilder);
        when(chatClientBuilder.build()).thenReturn(chatClient);
        proposalCollector = new ProposalCollector();
        chatService = new ChatService(chatClientBuilder, financialTools, proposalCollector);

        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.system(anyString())).thenReturn(requestSpec);
        when(requestSpec.advisors(any(Advisor[].class))).thenReturn(requestSpec);
        when(requestSpec.toolContext(anyMap())).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(responseSpec);
    }

    private TransactionProposal proposal(String description) {
        return new TransactionProposal(TransactionType.EXPENSE, new BigDecimal("50.00"),
                description, "Mercado", LocalDate.of(2026, 12, 29));
    }

    @Test
    void shouldWarnUserToSendOneOperationAtATimeWhenMultipleAreProposed() {
        when(responseSpec.content()).thenAnswer(invocation -> {
            proposalCollector.capture("s1", proposal("Mercado"));
            proposalCollector.capture("s1", proposal("Uber"));
            return "Vou registrar as duas transações para você.";
        });

        AiChatReply reply = chatService.reply("s1", "Gastei 50 no mercado e 50 no uber");

        assertNull(reply.proposal());
        assertFalse(reply.hasProposal());
        assertTrue(reply.reply().contains("mais de uma operação"));
        assertTrue(reply.reply().contains("uma operação por vez"));
        assertFalse(proposalCollector.hasMultiple("s1"));
    }

    @Test
    void shouldReturnProposalWhenOnlyOneIsCaptured() {
        when(responseSpec.content()).thenAnswer(invocation -> {
            proposalCollector.capture("s1", proposal("Mercado"));
            return "Confirma o registro de R$ 50,00 no mercado?";
        });

        AiChatReply reply = chatService.reply("s1", "Gastei 50 no mercado");

        assertNotNull(reply.proposal());
        assertEquals("Mercado", reply.proposal().description());
    }
}
