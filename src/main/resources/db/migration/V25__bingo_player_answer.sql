-- One submitted guess for one cell. player_id references the existing football player
-- table - this is the literal enforcement of "a player answer must reference an existing
-- player": a nonexistent player id is rejected by the foreign key before the service layer
-- even gets a chance to apply game rules.
--
-- A row only ever exists here for a submission that passed every precondition (session
-- open, cell not yet answered, player not yet used in this grid, verification-status policy
-- satisfied) - an invalid submission is rejected before insert and never consumes a slot.
-- is_correct/points_awarded distinguish a *valid but wrong* guess (persisted, 0 points) from
-- that rejection.
--
-- uq_bingo_answer_session_cell: one answer per cell per session (no re-answering).
-- uq_bingo_answer_session_player: the same football player cannot be submitted twice in one grid.
-- Both are re-checked by the service before insert, but these constraints are what actually
-- make two concurrent submissions for the same cell/player safe - exactly one wins.
CREATE TABLE bingo_player_answer (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    session_id      BIGINT       NOT NULL REFERENCES bingo_game_session(id) ON DELETE CASCADE,
    cell_id         BIGINT       NOT NULL REFERENCES bingo_cell(id),
    player_id       BIGINT       NOT NULL REFERENCES player(id),
    is_correct      BOOLEAN      NOT NULL,
    points_awarded  INTEGER      NOT NULL DEFAULT 0,
    submitted_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uq_bingo_answer_session_cell UNIQUE (session_id, cell_id),
    CONSTRAINT uq_bingo_answer_session_player UNIQUE (session_id, player_id),
    CONSTRAINT ck_bingo_answer_points CHECK (points_awarded >= 0),
    CONSTRAINT ck_bingo_answer_points_require_correct CHECK (is_correct OR points_awarded = 0)
);

CREATE INDEX idx_bingo_answer_session ON bingo_player_answer (session_id);
CREATE INDEX idx_bingo_answer_player ON bingo_player_answer (player_id);
