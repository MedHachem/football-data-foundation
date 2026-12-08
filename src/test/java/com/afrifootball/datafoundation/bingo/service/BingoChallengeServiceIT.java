package com.afrifootball.datafoundation.bingo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.afrifootball.datafoundation.AbstractIntegrationTest;
import com.afrifootball.datafoundation.bingo.entity.BingoCell;
import com.afrifootball.datafoundation.bingo.entity.BingoChallenge;
import com.afrifootball.datafoundation.exception.NotFoundException;

class BingoChallengeServiceIT extends AbstractIntegrationTest {

    @Autowired
    private BingoChallengeService challengeService;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @Transactional
    void creatingTodaysChallengeTwiceReturnsTheSameRow() {
        BingoChallenge first = challengeService.getOrCreateTodaysChallenge();
        BingoChallenge second = challengeService.getOrCreateTodaysChallenge();

        assertThat(second.getId()).isEqualTo(first.getId());
        Long count = jdbc.queryForObject(
                "SELECT count(*) FROM bingo_challenge WHERE challenge_date = ?", Long.class, LocalDate.now());
        assertThat(count).isEqualTo(1L);
    }

    @Test
    @Transactional
    void generatesASolvable4x4GridWithExactlyOneCriterionPerCell() {
        BingoChallenge challenge = challengeService.getOrCreateChallengeForDate(LocalDate.of(2031, 3, 15));
        List<BingoCell> cells = challengeService.getCells(challenge.getId());

        assertThat(cells).hasSize(16);

        Set<String> positions = cells.stream().map(c -> c.getRowIndex() + "," + c.getColIndex())
                .collect(Collectors.toSet());
        assertThat(positions).hasSize(16); // every (row, col) is distinct

        for (BingoCell cell : cells) {
            assertThat(cell.getPoints()).isGreaterThan(0);
            assertThat(cell.getPromptText()).isNotBlank();
            long criteriaSet = Stream.of(cell.getClub(), cell.getCountry(), cell.getCompetition(), cell.getPlayerPosition())
                    .filter(Objects::nonNull).count();
            assertThat(criteriaSet).as("cell %d should have exactly one criterion set", cell.getId()).isEqualTo(1);
        }
    }

    @Test
    @Transactional
    void differentDatesProduceIndependentChallenges() {
        BingoChallenge a = challengeService.getOrCreateChallengeForDate(LocalDate.of(2031, 4, 1));
        BingoChallenge b = challengeService.getOrCreateChallengeForDate(LocalDate.of(2031, 4, 2));

        assertThat(a.getId()).isNotEqualTo(b.getId());
        assertThat(a.getChallengeDate()).isEqualTo(LocalDate.of(2031, 4, 1));
        assertThat(b.getChallengeDate()).isEqualTo(LocalDate.of(2031, 4, 2));
    }

    @Test
    void getChallengeThrowsNotFoundForUnknownId() {
        assertThatThrownBy(() -> challengeService.getChallenge(-1L)).isInstanceOf(NotFoundException.class);
    }
}
