package com.finance.voice.application.moderation;

import org.springframework.stereotype.Service;

/**
 * Caso de uso da moderação explícita. Não é chamada automaticamente pelo chat
 * nem pela voz: quem decide moderar é o usuário ou a interface.
 */
@Service
public class ModerationService {

    private final ModerationPort moderationPort;

    public ModerationService(ModerationPort moderationPort) {
        this.moderationPort = moderationPort;
    }

    public ModerationVerdict check(String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Conteúdo é obrigatório");
        }
        return moderationPort.moderate(content.trim());
    }
}
