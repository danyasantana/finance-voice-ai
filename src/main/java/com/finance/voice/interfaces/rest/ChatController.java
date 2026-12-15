package com.finance.voice.interfaces.rest;

import com.finance.voice.application.assistant.AssistantService;
import com.finance.voice.application.assistant.ChatReplyView;
import com.finance.voice.interfaces.rest.dto.ChatRequest;
import com.finance.voice.interfaces.rest.dto.ChatResponse;
import com.finance.voice.interfaces.rest.dto.ChatMessageResponse;
import com.finance.voice.interfaces.rest.dto.ConfirmedActionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Assistente financeiro com confirmação.
 *
 * <p>A IA nunca registra uma transação diretamente: ela devolve uma
 * {@code pendingAction} que precisa ser confirmada por este endpoint.</p>
 */
@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    private final AssistantService assistantService;

    public ChatController(AssistantService assistantService) {
        this.assistantService = assistantService;
    }

    @PostMapping
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {
        log.debug("Chat request for session {}", request.sessionId());

        ChatReplyView reply = assistantService.chat(request.sessionId(), request.message());
        return ResponseEntity.ok(ChatResponse.from(reply));
    }

    @GetMapping("/history")
    public ResponseEntity<List<ChatMessageResponse>> history(
            @RequestParam(name = "sessionId", defaultValue = "default") String sessionId) {
        return ResponseEntity.ok(assistantService.history(sessionId).stream()
                .map(ChatMessageResponse::from)
                .toList());
    }

    @PostMapping("/actions/{actionId}/confirm")
    public ResponseEntity<ConfirmedActionResponse> confirm(@PathVariable UUID actionId) {
        log.info("Confirming pending action {}", actionId);
        return ResponseEntity.ok(ConfirmedActionResponse.from(assistantService.confirm(actionId)));
    }

    @PostMapping("/actions/{actionId}/cancel")
    public ResponseEntity<Void> cancel(@PathVariable UUID actionId) {
        log.info("Cancelling pending action {}", actionId);
        assistantService.cancel(actionId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{sessionId}")
    public ResponseEntity<Void> clearSession(@PathVariable String sessionId) {
        log.info("Clearing session: {}", sessionId);
        assistantService.clearSession(sessionId);
        return ResponseEntity.noContent().build();
    }
}
