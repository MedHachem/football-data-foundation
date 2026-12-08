package com.afrifootball.datafoundation.dto;

import com.afrifootball.datafoundation.entity.CompetitionType;

public record CompetitionRefDto(
        Long id,
        String name,
        String shortName,
        CompetitionType type,
        String countryIso3
) {
}
