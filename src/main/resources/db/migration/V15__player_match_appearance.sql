-- Per-player match-level stats. Same scaffold-only status as match (V14).
CREATE TABLE player_match_appearance (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    match_id           BIGINT       NOT NULL REFERENCES match(id) ON DELETE CASCADE,
    player_id          BIGINT       NOT NULL REFERENCES player(id),
    club_id            BIGINT       NOT NULL REFERENCES club(id), -- which side the player represented

    started            BOOLEAN      NOT NULL DEFAULT true,
    minutes_played     SMALLINT,
    goals              SMALLINT     NOT NULL DEFAULT 0,
    assists            SMALLINT     NOT NULL DEFAULT 0,
    yellow_cards       SMALLINT     NOT NULL DEFAULT 0,
    red_card           BOOLEAN      NOT NULL DEFAULT false,

    is_synthetic       BOOLEAN      NOT NULL DEFAULT false,
    data_source_id     BIGINT       NOT NULL REFERENCES data_source(id),
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uq_player_match_appearance UNIQUE (match_id, player_id),
    CONSTRAINT ck_pma_minutes CHECK (minutes_played IS NULL OR minutes_played BETWEEN 0 AND 120),
    CONSTRAINT ck_pma_goals CHECK (goals >= 0),
    CONSTRAINT ck_pma_assists CHECK (assists >= 0),
    CONSTRAINT ck_pma_yellow_cards CHECK (yellow_cards BETWEEN 0 AND 2)
);

CREATE INDEX idx_pma_match ON player_match_appearance (match_id);
CREATE INDEX idx_pma_player ON player_match_appearance (player_id);
