-- Bookkeeping for DevDataSeeder: lets it skip re-loading a seed file whose
-- content hasn't changed since the last application start, and detect when a
-- checked-in seed file WAS changed (checksum mismatch) so it can reload it.
-- This table exists in every environment (it's schema, not mock data) but stays
-- empty outside the dev profile, since nothing ever writes to it there.
CREATE TABLE dev_seed_metadata (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    seed_file   VARCHAR(255) NOT NULL,
    checksum    VARCHAR(64)  NOT NULL,
    row_count   INTEGER      NOT NULL,
    loaded_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uq_dev_seed_metadata_file UNIQUE (seed_file)
);
