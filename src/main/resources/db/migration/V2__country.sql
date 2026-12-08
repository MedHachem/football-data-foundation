-- Reference data table: real ISO country data, identical in every environment.
-- Not subject to MOCK/UNVERIFIED/VERIFIED provenance - this is static taxonomy,
-- not a record about an African football career.
CREATE TABLE country (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    iso3_code       VARCHAR(3)   NOT NULL,
    iso2_code       VARCHAR(2)   NOT NULL,
    name            VARCHAR(100) NOT NULL,
    confederation   VARCHAR(10),  -- e.g. 'CAF', 'UEFA' - nullable: not every country is African
    sub_region      VARCHAR(50), -- e.g. 'West Africa', 'North Africa' - informational grouping
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uq_country_iso3 UNIQUE (iso3_code),
    CONSTRAINT uq_country_iso2 UNIQUE (iso2_code),
    CONSTRAINT uq_country_name UNIQUE (name)
);

COMMENT ON TABLE country IS 'Real ISO-3166 reference data. Populated progressively; not mock data.';
