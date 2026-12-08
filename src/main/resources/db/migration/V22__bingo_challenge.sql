-- One Football Bingo daily challenge. Exactly one row per calendar day (uq_bingo_challenge_date) -
-- this is the database-level guarantee behind "daily challenge uniqueness", not just application logic:
-- BingoChallengeService.getOrCreateTodaysChallenge() can race under concurrent requests, and whichever
-- loses the insert simply re-reads the winner's row (see the service for how the conflict is handled).
--
-- min_verification_status is resolved from app.bingo.default-min-verification-status at generation
-- time and then frozen on the row - changing that property later never rewrites a past challenge's rule.
CREATE TABLE bingo_challenge (
    id                      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    challenge_date          DATE         NOT NULL,
    grid_size               SMALLINT     NOT NULL DEFAULT 4,
    min_verification_status VARCHAR(20)  NOT NULL DEFAULT 'VERIFIED',
    expires_at              TIMESTAMPTZ  NOT NULL,
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uq_bingo_challenge_date UNIQUE (challenge_date),
    -- 4x4 is the only supported grid for v1; the column exists so a future size change is
    -- additive (drop/replace this CHECK), not a schema rewrite.
    CONSTRAINT ck_bingo_challenge_grid_size CHECK (grid_size = 4),
    CONSTRAINT ck_bingo_challenge_min_verification_status
        CHECK (min_verification_status IN ('MOCK', 'UNVERIFIED', 'VERIFIED')),
    CONSTRAINT ck_bingo_challenge_expiry CHECK (expires_at > created_at)
);

CREATE INDEX idx_bingo_challenge_date ON bingo_challenge (challenge_date);
