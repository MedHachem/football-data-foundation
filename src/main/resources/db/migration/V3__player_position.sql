-- Reference data table: football position taxonomy, identical in every environment.
CREATE TABLE player_position (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code            VARCHAR(10)  NOT NULL,
    name            VARCHAR(50)  NOT NULL,
    category        VARCHAR(20)  NOT NULL,
    display_order   SMALLINT     NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uq_player_position_code UNIQUE (code),
    CONSTRAINT ck_player_position_category
        CHECK (category IN ('GOALKEEPER', 'DEFENDER', 'MIDFIELDER', 'FORWARD'))
);

COMMENT ON TABLE player_position IS 'Static position taxonomy. Not mock data.';
