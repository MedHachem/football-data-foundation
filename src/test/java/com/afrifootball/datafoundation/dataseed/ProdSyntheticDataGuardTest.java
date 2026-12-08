package com.afrifootball.datafoundation.dataseed;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Unit-level: no database needed, {@link JdbcTemplate} is mocked. The integration-level
 * behaviour (does this actually stop the app booting against a real Postgres with
 * synthetic rows present) was verified manually end-to-end during development; this test
 * locks in the guard's per-table decision logic going forward.
 */
@ExtendWith(MockitoExtension.class)
class ProdSyntheticDataGuardTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Test
    void doesNotThrowWhenNoTableHasSyntheticRows() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Long.class))).thenReturn(0L);

        new ProdSyntheticDataGuard(jdbcTemplate).run(null);
    }

    @Test
    void throwsWhenAnyTableHasSyntheticRows() {
        // "club" is the first table the guard checks, so it throws before querying any
        // other table - only that one call needs stubbing.
        when(jdbcTemplate.queryForObject(contains("FROM club "), eq(Long.class))).thenReturn(5L);

        assertThatThrownBy(() -> new ProdSyntheticDataGuard(jdbcTemplate).run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("club")
                .hasMessageContaining("5");
    }
}
