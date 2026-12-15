package com.finance.voice.interfaces.rest;

import com.finance.voice.application.assistant.AssistantService;
import com.finance.voice.application.assistant.ChatReplyView;
import com.finance.voice.interfaces.rest.dto.PendingActionResponse;
import com.finance.voice.interfaces.rest.dto.VoiceRequest;
import com.finance.voice.interfaces.rest.dto.VoiceResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Comando de voz: recebe o texto já transcrito no navegador e devolve a mesma
 * resposta do chat, com {@code pendingAction} quando houver operação.
 *
 * <p>A moderação não é aplicada implicitamente; ela fica disponível em
 * {@code POST /api/v1/moderation/check}.</p>
 */
@RestController
@RequestMapping("/api/v1/voice")
public class VoiceController {

    private static final Logger log = LoggerFactory.getLogger(VoiceController.class);

    private final AssistantService assistantService;

    public VoiceController(AssistantService assistantService) {
        this.assistantService = assistantService;
    }

    @PostMapping("/command")
    public ResponseEntity<VoiceResponse> processVoiceCommand(@RequestBody VoiceRequest request) {
        log.debug("Processing voice command");

        String sessionId = request.sessionId() == null
                ? "voice-" + UUID.randomUUID()
                : request.sessionId();

        ChatReplyView reply = assistantService.chat(sessionId, request.text());

        return ResponseEntity.ok(VoiceResponse.of(
                reply.reply(),
                sessionId,
                PendingActionResponse.from(reply.pendingAction())));
    }
}
