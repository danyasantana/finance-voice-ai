package com.finance.voice.interfaces.rest.dto;

public record VoiceResponse(
        String text,
        String sessionId,
        String audioBase64,
        PendingActionResponse pendingAction
) {

    public static VoiceResponse of(String text, String sessionId) {
        return new VoiceResponse(text, sessionId, null, null);
    }

    public static VoiceResponse of(
            String text, String sessionId, PendingActionResponse pendingAction) {
        return new VoiceResponse(text, sessionId, null, pendingAction);
    }
}
