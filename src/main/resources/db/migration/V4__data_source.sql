-- Describes *where* a record came from. Every provenance-tracked table below
-- (club, competition, season, player, ... ) carries a data_source_id FK.
--
-- is_synthetic = true marks sources that only ever produce development mock
-- data (e.g. the generator). It is a property of the source, independent from
-- verification_status on the records themselves - see player.is_synthetic
-- comment in V9 for why those two flags are not collapsed into one.
CREATE TABLE data_source (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name              VARCHAR(150) NOT NULL,
    source_type       VARCHAR(30)  NOT NULL,
    is_synthetic      BOOLEAN      NOT NULL DEFAULT false,
    reliability_score NUMERIC(3,2) CHECK (reliability_score IS NULL OR reliability_score BETWEEN 0 AND 1),
    url               VARCHAR(500),
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uq_data_source_name UNIQUE (name),
    CONSTRAINT ck_data_source_type CHECK (source_type IN (
        'MOCK_GENERATOR', 'MANUAL_ENTRY', 'OFFICIAL_FEED', 'THIRD_PARTY_API',
        'USER_SUBMISSION', 'WEB_SCRAPE'
    ))
);

COMMENT ON TABLE data_source IS 'Provenance catalogue. Rows are reference data; referencing an is_synthetic=true source is what makes a record mock data.';
