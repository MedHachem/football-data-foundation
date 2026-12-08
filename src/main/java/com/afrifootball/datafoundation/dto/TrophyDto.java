package com.afrifootball.datafoundation.dto;

import java.time.LocalDate;

import com.afrifootball.datafoundation.entity.TrophyType;
import com.afrifootball.datafoundation.entity.VerificationStatus;

public record TrophyDto(
        String competitionName,
        String seasonName,
        TrophyType trophyType,
        String teamName, // club or country name for TEAM_COMPETITION; null for INDIVIDUAL_AWARD
        String awardName, // set for INDIVIDUAL_AWARD
        LocalDate awardedDate,
        VerificationStatus verificationStatus
) {
}
