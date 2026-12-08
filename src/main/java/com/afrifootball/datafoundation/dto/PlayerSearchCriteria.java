package com.afrifootball.datafoundation.dto;

import com.afrifootball.datafoundation.entity.VerificationStatus;
import jakarta.validation.constraints.Size;

/**
 * Filters for {@code PlayerSearchService.search}. Pagination/sorting is a separate
 * {@link org.springframework.data.domain.Pageable} argument, kept out of this record so
 * the same criteria can be reused for a count-only query.
 */
public record PlayerSearchCriteria(
        @Size(max = 200) String nameQuery,
        String nationalityIso3,
        String positionCode,
        Long clubId,
        Long competitionId,
        VerificationStatus verificationStatus,
        Boolean syntheticOnly
) {
    public static PlayerSearchCriteria empty() {
        return new PlayerSearchCriteria(null, null, null, null, null, null, null);
    }
}
