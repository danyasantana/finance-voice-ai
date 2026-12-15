package com.finance.voice.interfaces.rest.dto;

import com.finance.voice.application.moderation.ModerationVerdict;

import java.util.List;

public record ModerationResponse(boolean approved, String reason, List<String> categories) {

    public static ModerationResponse from(ModerationVerdict verdict) {
        return new ModerationResponse(
                verdict.approved(),
                verdict.reason(),
                verdict.categories()
        );
    }
}
