package com.afrifootball.datafoundation.dto;

import java.time.LocalDate;

public record CompetitionSeasonDto(
        Long id,
        Long competitionId,
        String competitionName,
        String seasonName,
        LocalDate startDate,
        LocalDate endDate,
        boolean active
) {
}
