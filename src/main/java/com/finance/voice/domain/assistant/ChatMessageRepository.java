package com.finance.voice.domain.assistant;

import java.util.List;

public interface ChatMessageRepository {

    void save(ChatMessage message);

    List<ChatMessage> findBySession(String sessionId);

    void deleteBySession(String sessionId);
}
