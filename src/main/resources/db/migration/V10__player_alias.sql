-- Alternative names for a player: nicknames, alternate spellings/transliterations
-- ("Mohamed" vs "Mohammed"), maiden names, or known misspellings seen in the wild.
-- Feeds search (so an alias also matches) and PlayerSimilarityService.
CREATE TABLE player_alias (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    player_id         BIGINT       NOT NULL REFERENCES player(id) ON DELETE CASCADE,
    alias_name        VARCHAR(200) NOT NULL,
    alias_type        VARCHAR(20)  NOT NULL,
    locale            VARCHAR(10),
    is_primary        BOOLEAN      NOT NULL DEFAULT false,

    is_synthetic      BOOLEAN      NOT NULL DEFAULT false,
    data_source_id    BIGINT       NOT NULL REFERENCES data_source(id),
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),

    normalized_alias TEXT GENERATED ALWAYS AS (lower(f_unaccent_immutable(alias_name))) STORED,

    CONSTRAINT uq_player_alias UNIQUE (player_id, alias_name),
    CONSTRAINT ck_player_alias_type CHECK (alias_type IN (
        'NICKNAME', 'ALTERNATE_SPELLING', 'TRANSLITERATION', 'MAIDEN_NAME', 'MISSPELLING'
    ))
);

CREATE INDEX idx_player_alias_player ON player_alias (player_id);
CREATE INDEX idx_player_alias_normalized_trgm ON player_alias USING gin (normalized_alias gin_trgm_ops);
