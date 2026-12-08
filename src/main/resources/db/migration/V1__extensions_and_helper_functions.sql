-- Extensions and helper functions shared by later migrations.
-- Schema-only migration: no business data is inserted here.

-- pg_trgm: trigram similarity, powers autocomplete and PlayerSimilarityService duplicate detection.
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- btree_gist: lets a GiST exclusion constraint use a plain bigint equality operator,
-- which is what player_club_history uses to forbid two overlapping club spells.
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- unaccent: strips diacritics ("Traoré" -> "Traore") so alternate spellings and
-- transliterations match during search and duplicate detection.
CREATE EXTENSION IF NOT EXISTS unaccent;

-- unaccent() ships as STABLE (it depends on the text search dictionary), which
-- Postgres refuses to use inside a generated-column expression (requires IMMUTABLE).
-- The dictionary is effectively static for this application, so we wrap it in an
-- IMMUTABLE function. This is a well-known, deliberate trade-off: do not redefine
-- the "unaccent" text search dictionary at runtime, or normalized_name columns
-- computed with it could go stale until the next write.
CREATE OR REPLACE FUNCTION f_unaccent_immutable(input text)
RETURNS text AS
$$
SELECT unaccent('unaccent', input)
$$ LANGUAGE sql IMMUTABLE PARALLEL SAFE STRICT;

-- Generic "touch updated_at on every UPDATE" trigger function, attached per-table
-- in later migrations. Keeps audit timestamps correct regardless of which layer
-- (JPA, a future batch job, a manual psql fix) performs the update.
CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS trigger AS
$$
BEGIN
    NEW.updated_at = now();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;
