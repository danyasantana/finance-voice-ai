package com.finance.voice.infrastructure.persistence;

import com.finance.voice.domain.assistant.ChatMessage;
import com.finance.voice.domain.assistant.ChatMessageRepository;
import com.finance.voice.domain.assistant.ChatRole;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;

/**
 * Histórico de conversa persistido em {@code chat_messages}.
 */
@Repository
public class JdbcChatMessageRepository implements ChatMessageRepository {

    private final JdbcTemplate jdbc;
    private final RowMapper<ChatMessage> rowMapper;

    public JdbcChatMessageRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.rowMapper = this::mapRow;
    }

    @Override
    public void save(ChatMessage message) {
        String sql = """
                INSERT INTO chat_messages (id, session_id, role, content, created_at)
                VALUES (?, ?, ?, ?, ?)
                """;
        jdbc.update(sql,
                message.id(),
                message.sessionId(),
                message.role().getCode(),
                message.content(),
                Timestamp.valueOf(message.createdAt()));
    }

    @Override
    public List<ChatMessage> findBySession(String sessionId) {
        return jdbc.query("""
                SELECT id, session_id, role, content, created_at
                FROM chat_messages
                WHERE session_id = ?
                ORDER BY created_at ASC, id ASC
                """, rowMapper, sessionId);
    }

    @Override
    public void deleteBySession(String sessionId) {
        jdbc.update("DELETE FROM chat_messages WHERE session_id = ?", sessionId);
    }

    private ChatMessage mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new ChatMessage(
                rs.getObject("id", UUID.class),
                rs.getString("session_id"),
                ChatRole.fromCode(rs.getString("role")),
                rs.getString("content"),
                rs.getTimestamp("created_at").toLocalDateTime()
        );
    }
}
