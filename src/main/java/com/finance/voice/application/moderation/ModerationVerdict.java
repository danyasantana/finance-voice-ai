package com.finance.voice.application.moderation;

import java.util.List;

/**
 * Veredito da moderação de conteúdo.
 */
public record ModerationVerdict(boolean approved, String reason, List<String> categories) {

    public ModerationVerdict {
        categories = categories == null ? List.of() : List.copyOf(categories);
    }
}
