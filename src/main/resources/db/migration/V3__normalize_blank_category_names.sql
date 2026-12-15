-- V3: normaliza nomes de categoria em branco herdados do schema antigo.
--
-- O domínio exige nome não vazio; bases antigas permitiam '' (a coluna era
-- apenas NOT NULL). Renomeia para "Sem categoria", com sufixo do id caso já
-- exista uma categoria com esse nome para o mesmo tipo.

UPDATE categories c
SET name = CASE
        WHEN EXISTS (
            SELECT 1
            FROM categories other
            WHERE other.type = c.type
              AND other.id <> c.id
              AND lower(other.name) = lower('Sem categoria')
        ) THEN 'Sem categoria ' || left(c.id::text, 8)
        ELSE 'Sem categoria'
    END
WHERE btrim(coalesce(c.name, '')) = '';
