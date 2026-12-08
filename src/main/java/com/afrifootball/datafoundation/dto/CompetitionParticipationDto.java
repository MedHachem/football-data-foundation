package com.afrifootball.datafoundation.dto;

import com.afrifootball.datafoundation.entity.VerificationStatus;

public record CompetitionParticipationDto(
        Long competitionId,
        String competitionName,
        String seasonName,
        String side, // CLUB or COUNTRY
        String teamName, // club name or country name, whichever side is set
        Integer appearances,
        Integer goals,
        Integer assists,
        Integer minutesPlayed,
        VerificationStatus verificationStatus
) {
}
