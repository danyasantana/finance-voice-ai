-- V2: data da transação, unicidade de categorias e tabelas de suporte à IA.

-- 1. Data efetiva da transação (separada de created_at)
ALTER TABLE transactions ADD COLUMN transaction_date DATE;

UPDATE transactions
SET transaction_date = created_at::date
WHERE transaction_date IS NULL;

ALTER TABLE transactions ALTER COLUMN transaction_date SET NOT NULL;
ALTER TABLE transactions ALTER COLUMN transaction_date SET DEFAULT CURRENT_DATE;

CREATE INDEX idx_transactions_transaction_date ON transactions(transaction_date);

-- 2. Deduplicação de categorias (mesmo nome sem diferenciar maiúsculas + tipo)
UPDATE transactions t
SET category_id = keep.keep_id
FROM (
    SELECT id,
           first_value(id) OVER (PARTITION BY lower(name), type ORDER BY id) AS keep_id,
           row_number() OVER (PARTITION BY lower(name), type ORDER BY id) AS rn
    FROM categories
) keep
WHERE t.category_id = keep.id
  AND keep.rn > 1;

DELETE FROM categories c
USING (
    SELECT id,
           row_number() OVER (PARTITION BY lower(name), type ORDER BY id) AS rn
    FROM categories
) duplicates
WHERE c.id = duplicates.id
  AND duplicates.rn > 1;

CREATE UNIQUE INDEX uq_categories_name_type ON categories (lower(name), type);

-- 3. Ações pendentes de confirmação da IA
CREATE TABLE pending_actions (
    id UUID PRIMARY KEY,
    session_id VARCHAR(255) NOT NULL,
    type VARCHAR(40) NOT NULL,
    payload JSONB NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    expires_at TIMESTAMP NOT NULL,
    CONSTRAINT chk_pending_actions_status
        CHECK (status IN ('PENDING', 'CONFIRMED', 'CANCELLED', 'EXPIRED'))
);

CREATE INDEX idx_pending_actions_session_id ON pending_actions(session_id);
CREATE INDEX idx_pending_actions_status ON pending_actions(status);

-- 4. Histórico de conversas
CREATE TABLE chat_messages (
    id UUID PRIMARY KEY,
    session_id VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    content TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_chat_messages_role
        CHECK (role IN ('user', 'assistant', 'system'))
);

CREATE INDEX idx_chat_messages_session_created_at ON chat_messages(session_id, created_at);
