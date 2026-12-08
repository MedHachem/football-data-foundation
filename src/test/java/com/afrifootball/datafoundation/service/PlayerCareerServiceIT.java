package com.afrifootball.datafoundation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.afrifootball.datafoundation.AbstractIntegrationTest;
import com.afrifootball.datafoundation.dto.PlayerCareerDto;
import com.afrifootball.datafoundation.exception.NotFoundException;
import jakarta.persistence.EntityManagerFactory;

class PlayerCareerServiceIT extends AbstractIntegrationTest {

    @Autowired
    private PlayerCareerService careerService;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    void returnsFullCareerForAMultiClubPlayer() {
        Long playerId = jdbc.queryForObject("""
                SELECT player_id FROM player_club_history
                GROUP BY player_id HAVING count(*) >= 2
                ORDER BY player_id LIMIT 1
                """, Long.class);

        PlayerCareerDto career = careerService.getCareer(playerId);

        assertThat(career.player().id()).isEqualTo(playerId);
        assertThat(career.clubHistory()).hasSizeGreaterThanOrEqualTo(2);
        // Ordered by start date ascending - null-start (incomplete) rows sort first in Postgres by default,
        // so only assert ordering across the rows that do have a start date.
        var datedRows = career.clubHistory().stream().filter(h -> h.startDate() != null).toList();
        for (int i = 1; i < datedRows.size(); i++) {
            assertThat(datedRows.get(i).startDate()).isAfterOrEqualTo(datedRows.get(i - 1).startDate());
        }
    }

    @Test
    void handlesIncompleteHistoryGracefullyWithoutThrowing() {
        Long playerId = jdbc.queryForObject(
                "SELECT id FROM player WHERE date_of_birth IS NULL LIMIT 1", Long.class);

        PlayerCareerDto career = careerService.getCareer(playerId);

        assertThat(career.player().dateOfBirth()).isNull();
        assertThat(career.player().dateOfBirthConfidence().name()).isEqualTo("UNKNOWN");
        // Must not throw even though some history rows may have null dates/season/stats.
        assertThat(career.clubHistory()).isNotNull();
    }

    @Test
    void throwsNotFoundForUnknownPlayer() {
        assertThatThrownBy(() -> careerService.getCareer(-1L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void includesTrophiesAndParticipationsWhenPresent() {
        Long playerId = jdbc.queryForObject(
                "SELECT player_id FROM player_trophy GROUP BY player_id HAVING count(*) >= 1 LIMIT 1", Long.class);

        PlayerCareerDto career = careerService.getCareer(playerId);

        assertThat(career.trophies()).isNotEmpty();
        assertThat(career.trophies()).allSatisfy(t ->
                assertThat(t.trophyType()).isNotNull());
    }

    @Test
    void getCareerDoesNotCauseNPlusOneAcrossHistoryRows() {
        Long playerId = jdbc.queryForObject("""
                SELECT player_id FROM player_club_history
                GROUP BY player_id ORDER BY count(*) DESC LIMIT 1
                """, Long.class);

        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();

        PlayerCareerDto career = careerService.getCareer(playerId);

        // player + aliases + club history + participations + trophies = 5 queries total,
        // regardless of how many rows each of those returns.
        assertThat(statistics.getPrepareStatementCount())
                .as("JDBC statements for a player with %d club-history rows".formatted(career.clubHistory().size()))
                .isLessThanOrEqualTo(6);
    }
}
