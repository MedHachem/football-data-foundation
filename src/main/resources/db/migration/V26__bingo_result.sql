-- Immutable, pre-aggregated summary written once when a session finishes (all 16 cells
-- answered, or the challenge expired). challenge_id and participant_id are denormalized
-- from bingo_game_session deliberately: a future leaderboard ("top scores for challenge X")
-- reads this table directly, filtered/sorted by exactly those two columns plus total_score -
-- idx_bingo_result_challenge_score exists for that query even though no leaderboard
-- endpoint is implemented yet.
CREATE TABLE bingo_result (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    session_id       BIGINT       NOT NULL REFERENCES bingo_game_session(id),
    challenge_id     BIGINT       NOT NULL REFERENCES bingo_challenge(id),
    participant_id   UUID         NOT NULL,
    correct_count    INTEGER      NOT NULL,
    total_cells      INTEGER      NOT NULL,
    total_score      INTEGER      NOT NULL,
    completed_at     TIMESTAMPTZ  NOT NULL,
    duration_seconds INTEGER,

    CONSTRAINT uq_bingo_result_session UNIQUE (session_id),
    CONSTRAINT ck_bingo_result_counts CHECK (correct_count >= 0 AND correct_count <= total_cells),
    CONSTRAINT ck_bingo_result_score CHECK (total_score >= 0)
);

CREATE INDEX idx_bingo_result_challenge_score ON bingo_result (challenge_id, total_score DESC);
CREATE INDEX idx_bingo_result_participant ON bingo_result (participant_id);
