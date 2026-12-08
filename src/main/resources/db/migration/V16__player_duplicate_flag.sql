-- Candidate duplicate players surfaced by PlayerSimilarityService (name trigram
-- similarity, DOB proximity, alias overlap). A human (or an automated rule)
-- resolves each candidate to CONFIRMED_DUPLICATE or REJECTED.
CREATE TABLE player_duplicate_flag (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    player_id_a        BIGINT       NOT NULL REFERENCES player(id) ON DELETE CASCADE,
    player_id_b        BIGINT       NOT NULL REFERENCES player(id) ON DELETE CASCADE,
    similarity_score   NUMERIC(5,4) NOT NULL,
    match_basis        VARCHAR(50)  NOT NULL,
    status             VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    reviewed_by        VARCHAR(255),
    reviewed_at        TIMESTAMPTZ,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT ck_pdf_distinct_players CHECK (player_id_a <> player_id_b),
    CONSTRAINT ck_pdf_similarity_range CHECK (similarity_score BETWEEN 0 AND 1),
    CONSTRAINT ck_pdf_status CHECK (status IN ('PENDING', 'CONFIRMED_DUPLICATE', 'REJECTED')),
    CONSTRAINT ck_pdf_match_basis CHECK (match_basis IN (
        'NAME_TRIGRAM', 'ALIAS_MATCH', 'NAME_AND_DOB', 'MANUAL'
    ))
);

-- A pair (A, B) and (B, A) is the same candidate - normalise with least/greatest
-- so it can only be flagged once regardless of which player gets scanned first.
CREATE UNIQUE INDEX uq_player_duplicate_pair
    ON player_duplicate_flag (LEAST(player_id_a, player_id_b), GREATEST(player_id_a, player_id_b));

CREATE INDEX idx_pdf_status ON player_duplicate_flag (status);
