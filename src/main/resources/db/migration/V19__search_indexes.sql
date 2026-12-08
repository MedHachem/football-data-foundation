-- Cross-cutting composite indexes for query patterns expected from
-- PlayerSearchService / PlayerEligibilityService / CompetitionService / the
-- future games, beyond what each table's own migration already created.

-- "Players from country X who play position Y" (search filters, Bingo-style grids).
CREATE INDEX idx_player_nationality_position ON player (nationality_country_id, primary_position_id);

-- "What has club X won in competition edition Y" (trophy cabinet lookups).
CREATE INDEX idx_player_trophy_club_competition_season ON player_trophy (club_id, competition_season_id);

-- "Who represented country X (national team) in a given competition edition".
CREATE INDEX idx_pcp_country_competition_season ON player_competition_participation (country_id, competition_season_id);
