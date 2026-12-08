package com.afrifootball.datafoundation.dto;

import java.util.List;

/** Full career aggregate for PlayerCareerService - the shape all three games read a player's history through. */
public record PlayerCareerDto(
        PlayerDetailDto player,
        List<ClubHistoryEntryDto> clubHistory,
        List<CompetitionParticipationDto> competitionParticipations,
        List<TrophyDto> trophies
) {
}
