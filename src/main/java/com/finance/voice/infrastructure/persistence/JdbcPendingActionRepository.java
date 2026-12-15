package com.finance.voice.infrastructure.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finance.voice.domain.assistant.PendingAction;
import com.finance.voice.domain.assistant.PendingActionRepository;
import com.finance.voice.domain.assistant.PendingActionStatus;
import com.finance.voice.domain.assistant.PendingActionType;
import com.finance.voice.domain.assistant.TransactionProposal;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador JDBC de ações pendentes.
 *
 * <p>{@code payload} é JSONB, por isso o mapeamento fica em JDBC em vez de JPA:
 * evita configuração específica de dialeto para um campo que é um documento.</p>
 */
@Repository
public class JdbcPendingActionRepository implements PendingActionRepository {

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    private final RowMapper<PendingAction> rowMapper;

    public JdbcPendingActionRepository(JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
        this.rowMapper = this::mapRow;
    }

    @Override
    @Transactional
    public PendingAction save(PendingAction action) {
        String sql = """
                INSERT INTO pending_actions
                    (id, session_id, type, payload, status, created_at, updated_at, expires_at)
                VALUES (?, ?, ?, ?::jsonb, ?, ?, ?, ?)
                """;

        jdbc.update(sql,
                action.id(),
                action.sessionId(),
                action.type().name(),
                toJson(action.proposal()),
                action.status().name(),
                Timestamp.valueOf(action.createdAt()),
                Timestamp.valueOf(action.updatedAt()),
                Timestamp.valueOf(action.expiresAt()));

        return action;
    }

    @Override
    public Optional<PendingAction> findById(UUID id) {
        List<PendingAction> found = jdbc.query(
                "SELECT * FROM pending_actions WHERE id = ?", rowMapper, id);
        return found.stream().findFirst();
    }

    @Override
    @Transactional
    public Optional<PendingAction> findByIdForUpdate(UUID id) {
        List<PendingAction> found = jdbc.query(
                "SELECT * FROM pending_actions WHERE id = ? FOR UPDATE", rowMapper, id);
        return found.stream().findFirst();
    }

    @Override
    @Transactional
    public boolean markStatusIfPending(UUID id, PendingActionStatus status, LocalDateTime updatedAt) {
        String sql = """
                UPDATE pending_actions
                   SET status = ?, updated_at = ?
                 WHERE id = ? AND status = 'PENDING'
                """;
        return jdbc.update(sql, status.name(), Timestamp.valueOf(updatedAt), id) > 0;
    }

    @Override
    @Transactional
    public void cancelPendingBySession(String sessionId, LocalDateTime updatedAt) {
        String sql = """
                UPDATE pending_actions
                   SET status = 'CANCELLED', updated_at = ?
                 WHERE session_id = ? AND status = 'PENDING'
                """;
        jdbc.update(sql, Timestamp.valueOf(updatedAt), sessionId);
    }

    private PendingAction mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new PendingAction(
                rs.getObject("id", UUID.class),
                rs.getString("session_id"),
                PendingActionType.valueOf(rs.getString("type")),
                PendingActionStatus.valueOf(rs.getString("status")),
                fromJson(rs.getString("payload")),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime(),
                rs.getTimestamp("expires_at").toLocalDateTime()
        );
    }

    private String toJson(TransactionProposal proposal) {
        try {
            return objectMapper.writeValueAsString(proposal);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar proposta pendente", e);
        }
    }

    private TransactionProposal fromJson(String payload) {
        try {
            return objectMapper.readValue(payload, TransactionProposal.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao ler proposta pendente", e);
        }
    }
}
