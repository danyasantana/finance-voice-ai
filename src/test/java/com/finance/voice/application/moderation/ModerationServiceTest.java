package com.finance.voice.application.moderation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ModerationServiceTest {

    @Mock
    private ModerationPort moderationPort;

    @InjectMocks
    private ModerationService moderationService;

    @Test
    void shouldDelegateTrimmedContentToPort() {
        ModerationVerdict verdict = new ModerationVerdict(false, "spam", List.of("spam"));
        when(moderationPort.moderate("compre agora")).thenReturn(verdict);

        assertEquals(verdict, moderationService.check("  compre agora  "));
        verify(moderationPort).moderate("compre agora");
    }

    @Test
    void shouldRejectBlankContent() {
        assertThrows(IllegalArgumentException.class, () -> moderationService.check("   "));
    }
}
