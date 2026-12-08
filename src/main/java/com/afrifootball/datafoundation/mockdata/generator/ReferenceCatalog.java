package com.afrifootball.datafoundation.mockdata.generator;

import java.time.LocalDate;
import java.util.List;

/**
 * Fixed, hand-curated catalogue of countries, clubs, competitions and seasons used to
 * generate the dev mock dataset.
 *
 * <p>Club and competition names echo real African football entities, as agreed for dev
 * realism - but every row the generator produces from this catalogue is written with
 * {@code is_synthetic=true} and no real rosters, statistics or results are attached to it
 * anywhere in this package. See {@code seed/dev/README.md} for the full disclosure.
 */
final class ReferenceCatalog {

    private ReferenceCatalog() {
    }

    record CountryRef(String iso3, String name) {
    }

    record ClubRef(String code, String name, String shortName, String countryIso3, String city, int foundedYear) {
    }

    record CompetitionRef(String code, String name, String shortName, String type, String countryIso3,
                           String confederation, Integer tier) {
    }

    record SeasonRef(String name, LocalDate start, LocalDate end) {
    }

    record PositionRef(String code, String category, int weight) {
    }

    // Mirrors V20__reference_data_seed.sql. Weights drive the generator's position
    // distribution (~10% GK, ~35% DEF, ~35% MID, ~20% FWD) and are not persisted.
    static final List<PositionRef> POSITIONS = List.of(
            new PositionRef("GK", "GOALKEEPER", 10),
            new PositionRef("CB", "DEFENDER", 10),
            new PositionRef("LB", "DEFENDER", 7),
            new PositionRef("RB", "DEFENDER", 7),
            new PositionRef("LWB", "DEFENDER", 5),
            new PositionRef("RWB", "DEFENDER", 5),
            new PositionRef("DM", "MIDFIELDER", 8),
            new PositionRef("CM", "MIDFIELDER", 10),
            new PositionRef("AM", "MIDFIELDER", 8),
            new PositionRef("LM", "MIDFIELDER", 5),
            new PositionRef("RM", "MIDFIELDER", 5),
            new PositionRef("LW", "FORWARD", 6),
            new PositionRef("RW", "FORWARD", 6),
            new PositionRef("SS", "FORWARD", 3),
            new PositionRef("ST", "FORWARD", 5)
    );

    static final List<CountryRef> COUNTRIES = List.of(
            new CountryRef("NGA", "Nigeria"),
            new CountryRef("SEN", "Senegal"),
            new CountryRef("GHA", "Ghana"),
            new CountryRef("CIV", "Côte d'Ivoire"),
            new CountryRef("MAR", "Morocco"),
            new CountryRef("EGY", "Egypt"),
            new CountryRef("DZA", "Algeria"),
            new CountryRef("TUN", "Tunisia"),
            new CountryRef("CMR", "Cameroon"),
            new CountryRef("ZAF", "South Africa")
    );

    // 30 clubs: three per country. Founded years are plausible placeholders, not
    // researched facts - do not treat them as historically accurate.
    static final List<ClubRef> CLUBS = List.of(
            new ClubRef("NGA-ENY", "Enyimba FC", "Enyimba", "NGA", "Aba", 1976),
            new ClubRef("NGA-KAN", "Kano Pillars", "Pillars", "NGA", "Kano", 1990),
            new ClubRef("NGA-RIV", "Rivers United", "Rivers Utd", "NGA", "Port Harcourt", 2016),

            new ClubRef("SEN-CAS", "Casa Sports", "Casa Sports", "SEN", "Ziguinchor", 1963),
            new ClubRef("SEN-JAR", "AS Jaraaf", "Jaraaf", "SEN", "Dakar", 1942),
            new ClubRef("SEN-TEU", "Teungueth FC", "Teungueth", "SEN", "Rufisque", 2004),

            new ClubRef("GHA-KOT", "Asante Kotoko", "Kotoko", "GHA", "Kumasi", 1935),
            new ClubRef("GHA-HOA", "Accra Hearts of Oak", "Hearts of Oak", "GHA", "Accra", 1911),
            new ClubRef("GHA-ADU", "Aduana Stars", "Aduana Stars", "GHA", "Dormaa Ahenkro", 1974),

            new ClubRef("CIV-ASE", "ASEC Mimosas", "ASEC", "CIV", "Abidjan", 1948),
            new ClubRef("CIV-AFR", "Africa Sports National", "Africa Sports", "CIV", "Abidjan", 1947),
            new ClubRef("CIV-STA", "Stade d'Abidjan", "Stade d'Abidjan", "CIV", "Abidjan", 1936),

            new ClubRef("MAR-RAJ", "Raja Club Athletic", "Raja CA", "MAR", "Casablanca", 1949),
            new ClubRef("MAR-WYD", "Wydad Athletic Club", "Wydad AC", "MAR", "Casablanca", 1937),
            new ClubRef("MAR-FAR", "FAR Rabat", "FAR Rabat", "MAR", "Rabat", 1958),

            new ClubRef("EGY-AHL", "Al Ahly SC", "Al Ahly", "EGY", "Cairo", 1907),
            new ClubRef("EGY-ZAM", "Zamalek SC", "Zamalek", "EGY", "Cairo", 1911),
            new ClubRef("EGY-MAS", "Al Masry SC", "Al Masry", "EGY", "Port Said", 1920),

            new ClubRef("DZA-SET", "ES Sétif", "ES Sétif", "DZA", "Sétif", 1958),
            new ClubRef("DZA-CRB", "CR Belouizdad", "CR Belouizdad", "DZA", "Algiers", 1962),
            new ClubRef("DZA-MCA", "MC Alger", "MC Alger", "DZA", "Algiers", 1921),

            new ClubRef("TUN-EST", "Espérance Sportive de Tunis", "Espérance", "TUN", "Tunis", 1919),
            new ClubRef("TUN-ETS", "Étoile Sportive du Sahel", "Étoile du Sahel", "TUN", "Sousse", 1925),
            new ClubRef("TUN-CAF", "Club Africain", "Club Africain", "TUN", "Tunis", 1920),

            new ClubRef("CMR-CAN", "Canon Yaoundé", "Canon", "CMR", "Yaoundé", 1930),
            new ClubRef("CMR-COT", "Coton Sport FC", "Coton Sport", "CMR", "Garoua", 1986),
            new ClubRef("CMR-UNI", "Union Douala", "Union Douala", "CMR", "Douala", 1957),

            new ClubRef("ZAF-CHI", "Kaizer Chiefs", "Chiefs", "ZAF", "Johannesburg", 1970),
            new ClubRef("ZAF-PIR", "Orlando Pirates", "Pirates", "ZAF", "Johannesburg", 1937),
            new ClubRef("ZAF-SUN", "Mamelodi Sundowns", "Sundowns", "ZAF", "Pretoria", 1970)
    );

    // 8 competitions: five domestic leagues, two continental club competitions open to
    // clubs from any country, one continental national-team competition.
    static final List<CompetitionRef> COMPETITIONS = List.of(
            new CompetitionRef("EGY-PL", "Egyptian Premier League", "EPL", "LEAGUE", "EGY", "CAF", 1),
            new CompetitionRef("MAR-BOT", "Botola Pro", "Botola", "LEAGUE", "MAR", "CAF", 1),
            new CompetitionRef("NGA-NPFL", "Nigeria Professional Football League", "NPFL", "LEAGUE", "NGA", "CAF", 1),
            new CompetitionRef("ZAF-PSL", "South African Premiership", "PSL", "LEAGUE", "ZAF", "CAF", 1),
            new CompetitionRef("GHA-PL", "Ghana Premier League", "GPL", "LEAGUE", "GHA", "CAF", 1),
            new CompetitionRef("CAF-CL", "CAF Champions League", "CAF CL", "CONTINENTAL_CLUB", null, "CAF", 1),
            new CompetitionRef("CAF-CC", "CAF Confederation Cup", "CAF CC", "CONTINENTAL_CLUB", null, "CAF", 2),
            new CompetitionRef("AFCON", "Africa Cup of Nations", "AFCON", "CONTINENTAL_NATIONAL", null, "CAF", null)
    );

    // 5 seasons, the most recent one ongoing relative to the generator's reference date.
    static final List<SeasonRef> SEASONS = List.of(
            new SeasonRef("2022/2023", LocalDate.of(2022, 8, 1), LocalDate.of(2023, 6, 30)),
            new SeasonRef("2023/2024", LocalDate.of(2023, 8, 1), LocalDate.of(2024, 6, 30)),
            new SeasonRef("2024/2025", LocalDate.of(2024, 8, 1), LocalDate.of(2025, 6, 30)),
            new SeasonRef("2025/2026", LocalDate.of(2025, 8, 1), LocalDate.of(2026, 6, 30)),
            new SeasonRef("2026/2027", LocalDate.of(2026, 8, 1), LocalDate.of(2027, 6, 30))
    );

    // AFCON does not run every season - modelled by simply not creating a
    // competition_season row for the seasons it skips.
    static final List<String> AFCON_SEASONS = List.of("2023/2024", "2025/2026");
}
