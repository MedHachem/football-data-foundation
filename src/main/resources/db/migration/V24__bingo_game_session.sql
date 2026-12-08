-- One participant's attempt at one day's challenge. participant_id is an opaque UUID the
-- client generates and stores locally (e.g. browser localStorage) - there is no user/auth
-- system in this application, and building one is out of scope for the first game. It is
-- deliberately NOT a foreign key: there is no participants table, nothing else is known
-- about who it identifies, and it never needs to be.
--
-- uq_bingo_session_challenge_participant is the database-level guarantee that a participant
-- cannot play the same day's challenge twice.
CREATE TABLE bingo_game_session (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    challenge_id    BIGINT       NOT NULL REFERENCES bingo_challenge(id),
    participant_id  UUID         NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'IN_PROGRESS',
    started_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    completed_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version         INTEGER      NOT NULL DEFAULT 0,

    CONSTRAINT uq_bingo_session_challenge_participant UNIQUE (challenge_id, participant_id),
    CONSTRAINT ck_bingo_session_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'EXPIRED')),
    CONSTRAINT ck_bingo_session_completed_at
        CHECK (status = 'IN_PROGRESS' OR completed_at IS NOT NULL)
);

CREATE TRIGGER trg_bingo_game_session_updated_at
    BEFORE UPDATE ON bingo_game_session
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE INDEX idx_bingo_session_participant ON bingo_game_session (participant_id);
CREATE INDEX idx_bingo_session_challenge ON bingo_game_session (challenge_id);
