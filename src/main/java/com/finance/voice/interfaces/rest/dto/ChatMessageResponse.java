package com.finance.voice.interfaces.rest.dto;

import com.finance.voice.application.assistant.ChatMessageView;

import java.time.LocalDateTime;

public record ChatMessageResponse(
        String id,
        String role,
        String content,
        LocalDateTime createdAt
) {

    public static ChatMessageResponse from(ChatMessageView view) {
        return new ChatMessageResponse(
                view.id(),
                view.role(),
                view.content(),
                view.createdAt()
        );
    }
}
