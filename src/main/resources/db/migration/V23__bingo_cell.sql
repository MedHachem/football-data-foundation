-- One of the 16 cells in a challenge's 4x4 grid. The criterion is exactly one of
-- club_id/country_id/competition_id/player_position_id, matching category_id - enforced
-- structurally by ck_bingo_cell_exactly_one_criterion (Postgres' built-in num_nonnulls()).
-- There is no trigger enforcing that the populated FK matches the category: every row here
-- is written exclusively by BingoChallengeService (no endpoint lets a client create cells),
-- so that pairing is an application-code invariant, not one that needs database enforcement
-- against untrusted input.
CREATE TABLE bingo_cell (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    challenge_id        BIGINT       NOT NULL REFERENCES bingo_challenge(id) ON DELETE CASCADE,
    row_index           SMALLINT     NOT NULL,
    col_index           SMALLINT     NOT NULL,
    category_id         BIGINT       NOT NULL REFERENCES bingo_cell_category(id),

    club_id             BIGINT       REFERENCES club(id),
    country_id          BIGINT       REFERENCES country(id),
    competition_id       BIGINT       REFERENCES competition(id),
    player_position_id BIGINT       REFERENCES player_position(id),

    difficulty          VARCHAR(10)  NOT NULL,
    points              INTEGER      NOT NULL,
    prompt_text         VARCHAR(300) NOT NULL,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uq_bingo_cell_position UNIQUE (challenge_id, row_index, col_index),
    CONSTRAINT ck_bingo_cell_row CHECK (row_index BETWEEN 0 AND 3),
    CONSTRAINT ck_bingo_cell_col CHECK (col_index BETWEEN 0 AND 3),
    CONSTRAINT ck_bingo_cell_difficulty CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD')),
    CONSTRAINT ck_bingo_cell_points CHECK (points > 0),
    CONSTRAINT ck_bingo_cell_exactly_one_criterion
        CHECK (num_nonnulls(club_id, country_id, competition_id, player_position_id) = 1)
);

CREATE INDEX idx_bingo_cell_challenge ON bingo_cell (challenge_id);
