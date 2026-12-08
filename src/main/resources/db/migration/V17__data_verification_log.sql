-- Append-only audit trail of verification_status changes across all
-- provenance-tracked tables. Intentionally polymorphic (entity_type/entity_id,
-- no FK) since this is a cross-cutting log, not a join path any query relies on -
-- the one deliberate exception to "no polymorphic references" in this schema.
CREATE TABLE data_verification_log (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    entity_type       VARCHAR(50)  NOT NULL,
    entity_id         BIGINT       NOT NULL,
    previous_status   VARCHAR(20),
    new_status        VARCHAR(20)  NOT NULL,
    verified_by       VARCHAR(255),
    verified_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    note              TEXT,

    CONSTRAINT ck_dvl_new_status CHECK (new_status IN ('MOCK', 'UNVERIFIED', 'VERIFIED')),
    CONSTRAINT ck_dvl_previous_status
        CHECK (previous_status IS NULL OR previous_status IN ('MOCK', 'UNVERIFIED', 'VERIFIED'))
);

CREATE INDEX idx_dvl_entity ON data_verification_log (entity_type, entity_id);
