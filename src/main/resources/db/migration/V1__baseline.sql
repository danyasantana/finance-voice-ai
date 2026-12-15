-- V1: baseline do schema existente (Finance Voice AI)
-- Em bancos já criados, o Flyway usa baseline-on-migrate e marca esta versão
-- sem executá-la. Em bancos novos, este script cria tudo do zero.

CREATE TABLE categories (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    type VARCHAR(20) NOT NULL CHECK (type IN ('INCOME', 'EXPENSE'))
);

CREATE TABLE transactions (
    id UUID PRIMARY KEY,
    category_id UUID NOT NULL REFERENCES categories(id),
    type VARCHAR(20) NOT NULL CHECK (type IN ('INCOME', 'EXPENSE')),
    amount DECIMAL(19,4) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'BRL',
    description TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_transactions_category_id ON transactions(category_id);
CREATE INDEX idx_transactions_type ON transactions(type);
CREATE INDEX idx_transactions_created_at ON transactions(created_at);

INSERT INTO categories (id, name, type) VALUES
    ('a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11', 'Alimentação', 'EXPENSE'),
    ('a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a12', 'Transporte', 'EXPENSE'),
    ('a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a13', 'Moradia', 'EXPENSE'),
    ('a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a14', 'Lazer', 'EXPENSE'),
    ('a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a15', 'Salário', 'INCOME'),
    ('a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a16', 'Freelance', 'INCOME')
ON CONFLICT (id) DO NOTHING;
