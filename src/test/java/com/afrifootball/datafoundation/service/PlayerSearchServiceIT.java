package com.afrifootball.datafoundation.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.afrifootball.datafoundation.AbstractIntegrationTest;
import com.afrifootball.datafoundation.dto.PlayerAutocompleteResultDto;
import com.afrifootball.datafoundation.dto.PlayerSearchCriteria;
import com.afrifootball.datafoundation.dto.PlayerSummaryDto;
import com.afrifootball.datafoundation.entity.VerificationStatus;
import jakarta.persistence.EntityManagerFactory;

class PlayerSearchServiceIT extends AbstractIntegrationTest {

    @Autowired
    private PlayerSearchService searchService;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    void filtersByNationality() {
        Long expectedCount = jdbc.queryForObject(
                "SELECT count(*) FROM player p JOIN country c ON c.id = p.nationality_country_id WHERE c.iso3_code = 'NGA'",
                Long.class);

        PlayerSearchCriteria criteria = new PlayerSearchCriteria(null, "NGA", null, null, null, null, null);
        Page<PlayerSummaryDto> page = searchService.search(criteria, PageRequest.of(0, 500));

        assertThat(page.getTotalElements()).isEqualTo(expectedCount);
        assertThat(page.getContent()).isNotEmpty().allMatch(p -> "NGA".equals(p.nationalityIso3()));
    }

    @Test
    void filtersByPosition() {
        PlayerSearchCriteria criteria = new PlayerSearchCriteria(null, null, "GK", null, null, null, null);
        Page<PlayerSummaryDto> page = searchService.search(criteria, PageRequest.of(0, 500));

        assertThat(page.getContent()).isNotEmpty().allMatch(p -> "GK".equals(p.positionCode()));
    }

    @Test
    void filtersByVerificationStatus() {
        for (VerificationStatus status : VerificationStatus.values()) {
            Long expectedCount = jdbc.queryForObject(
                    "SELECT count(*) FROM player WHERE verification_status = ?", Long.class, status.name());

            PlayerSearchCriteria criteria = new PlayerSearchCriteria(null, null, null, null, null, status, null);
            Page<PlayerSummaryDto> page = searchService.search(criteria, PageRequest.of(0, 500));

            assertThat(page.getTotalElements()).as("count for status " + status).isEqualTo(expectedCount);
            assertThat(page.getContent()).allMatch(p -> p.verificationStatus() == status);
        }
    }

    @Test
    void paginationSplitsResultsCorrectly() {
        Page<PlayerSummaryDto> firstPage = searchService.search(PlayerSearchCriteria.empty(), PageRequest.of(0, 50));
        Page<PlayerSummaryDto> secondPage = searchService.search(PlayerSearchCriteria.empty(), PageRequest.of(1, 50));

        assertThat(firstPage.getTotalElements()).isEqualTo(300);
        assertThat(firstPage.getContent()).hasSize(50);
        assertThat(secondPage.getContent()).hasSize(50);
        assertThat(firstPage.getContent()).doesNotContainAnyElementsOf(secondPage.getContent());
    }

    @Test
    void autocompleteMatchesByPrefixCaseInsensitively() {
        String firstName = jdbc.queryForObject("SELECT first_name FROM player LIMIT 1", String.class);
        String prefix = firstName.substring(0, Math.min(3, firstName.length())).toUpperCase();

        var results = searchService.autocomplete(prefix, 20);

        assertThat(results).isNotEmpty();
        assertThat(results).allMatch(r -> r.displayName().toLowerCase().contains(firstName.substring(0, 1).toLowerCase()));
    }

    @Test
    void autocompleteReturnsEmptyForNoMatch() {
        var results = searchService.autocomplete("zzzxxxqqqnonexistent", 20);
        assertThat(results).isEmpty();
    }

    @Test
    void autocompleteReturnsEmptyForBlankInput() {
        assertThat(searchService.autocomplete("", 20)).isEmpty();
        assertThat(searchService.autocomplete(null, 20)).isEmpty();
    }

    @Test
    void searchDoesNotCauseNPlusOneRegardlessOfPageSize() {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();

        Page<PlayerSummaryDto> page = searchService.search(PlayerSearchCriteria.empty(), PageRequest.of(0, 200));

        assertThat(page.getContent()).hasSize(200);
        // One content query (with fetch joins) + one count query. If nationality/position were
        // lazily loaded per row instead of fetch-joined, this would scale with page size (200+).
        assertThat(statistics.getPrepareStatementCount())
                .as("JDBC statements prepared for a 200-row page")
                .isLessThanOrEqualTo(4);
    }
}
