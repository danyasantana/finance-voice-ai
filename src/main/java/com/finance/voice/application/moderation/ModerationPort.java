package com.finance.voice.application.moderation;

/**
 * Porta de moderação de conteúdo. A implementação concreta vive na
 * infraestrutura e usa o modelo local.
 */
public interface ModerationPort {

    ModerationVerdict moderate(String content);
}
