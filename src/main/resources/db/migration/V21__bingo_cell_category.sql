-- Reference taxonomy for Football Bingo cell criteria. Static, like player_position -
-- not subject to MOCK/VERIFIED provenance (it's game-rule taxonomy, not football data).
--
-- Each category maps to exactly one of the criterion columns on bingo_cell (V23) and to
-- exactly one PlayerEligibilityService check method - see that service for the mapping.
CREATE TABLE bingo_cell_category (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code        VARCHAR(20)  NOT NULL,
    name        VARCHAR(100) NOT NULL,
    description TEXT,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uq_bingo_cell_category_code UNIQUE (code)
);

INSERT INTO bingo_cell_category (code, name, description) VALUES
    ('CLUB',        'Club',        'Player has been registered at a specific club at any point in their career'),
    ('NATIONALITY', 'Nationality', 'Player holds a specific nationality (primary or secondary)'),
    ('COMPETITION', 'Competition', 'Player has participated in any edition of a specific competition'),
    ('TROPHY',      'Trophy',      'Player has won a trophy or individual award in any edition of a specific competition'),
    ('POSITION',    'Position',    'Player primarily plays a specific position');
