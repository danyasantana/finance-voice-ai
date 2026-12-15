package com.finance.voice.interfaces.rest.dto;

import com.finance.voice.application.settings.AiSettingsView;

public record AiSettingsResponse(String provider, String chatModel, String embeddingModel) {

    public static AiSettingsResponse from(AiSettingsView view) {
        return new AiSettingsResponse(view.provider(), view.chatModel(), view.embeddingModel());
    }
}
