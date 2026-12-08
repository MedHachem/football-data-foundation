-- Real reference data, loaded in every environment (including production).
-- This is NOT mock data: ISO country codes, the football position taxonomy and
-- the data-source catalogue are all factual, static, and required for the
-- schema's FK constraints to be satisfiable at all - e.g. inserting the first
-- real player in production requires at least one country and one data_source
-- row to exist.
--
-- Scoped to the 10 African countries relevant to the current platform; more
-- can be appended by a later additive migration (e.g. V21) as real data
-- coverage expands - that is the intended "progressive import" path for
-- reference data, same as for entity data.

INSERT INTO country (iso3_code, iso2_code, name, confederation, sub_region) VALUES
    ('NGA', 'NG', 'Nigeria',       'CAF', 'West Africa'),
    ('SEN', 'SN', 'Senegal',       'CAF', 'West Africa'),
    ('GHA', 'GH', 'Ghana',         'CAF', 'West Africa'),
    ('CIV', 'CI', 'Côte d''Ivoire','CAF', 'West Africa'),
    ('MAR', 'MA', 'Morocco',       'CAF', 'North Africa'),
    ('EGY', 'EG', 'Egypt',         'CAF', 'North Africa'),
    ('DZA', 'DZ', 'Algeria',       'CAF', 'North Africa'),
    ('TUN', 'TN', 'Tunisia',       'CAF', 'North Africa'),
    ('CMR', 'CM', 'Cameroon',      'CAF', 'Central Africa'),
    ('ZAF', 'ZA', 'South Africa',  'CAF', 'Southern Africa');

INSERT INTO player_position (code, name, category, display_order) VALUES
    ('GK',  'Goalkeeper',            'GOALKEEPER', 1),
    ('CB',  'Centre-Back',           'DEFENDER',   2),
    ('LB',  'Left-Back',             'DEFENDER',   3),
    ('RB',  'Right-Back',            'DEFENDER',   4),
    ('LWB', 'Left Wing-Back',        'DEFENDER',   5),
    ('RWB', 'Right Wing-Back',       'DEFENDER',   6),
    ('DM',  'Defensive Midfielder',  'MIDFIELDER', 7),
    ('CM',  'Central Midfielder',    'MIDFIELDER', 8),
    ('AM',  'Attacking Midfielder',  'MIDFIELDER', 9),
    ('LM',  'Left Midfielder',       'MIDFIELDER', 10),
    ('RM',  'Right Midfielder',      'MIDFIELDER', 11),
    ('LW',  'Left Winger',           'FORWARD',    12),
    ('RW',  'Right Winger',          'FORWARD',    13),
    ('SS',  'Second Striker',        'FORWARD',    14),
    ('ST',  'Striker',               'FORWARD',    15);

INSERT INTO data_source (name, source_type, is_synthetic, reliability_score, url) VALUES
    ('Synthetic Mock Data Generator',   'MOCK_GENERATOR',   true,  NULL, NULL),
    ('Manual Data Entry',               'MANUAL_ENTRY',     false, NULL, NULL),
    ('Official Federation Feed',        'OFFICIAL_FEED',    false, NULL, NULL),
    ('Third-Party Football Data API',   'THIRD_PARTY_API',  false, NULL, NULL),
    ('User-Submitted Correction',       'USER_SUBMISSION',  false, NULL, NULL),
    ('Automated Web Scrape',            'WEB_SCRAPE',       false, NULL, NULL);
