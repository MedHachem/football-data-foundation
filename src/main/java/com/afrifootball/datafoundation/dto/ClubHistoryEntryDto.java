package com.afrifootball.datafoundation.dto;

import java.time.LocalDate;

import com.afrifootball.datafoundation.entity.DateConfidence;
import com.afrifootball.datafoundation.entity.TransferType;
import com.afrifootball.datafoundation.entity.VerificationStatus;

public record ClubHistoryEntryDto(
        Long clubId,
        String clubName,
        String clubCountryIso3,
        String seasonName,
        LocalDate startDate,
        LocalDate endDate,
        DateConfidence startDateConfidence,
        DateConfidence endDateConfidence,
        TransferType transferType,
        Integer shirtNumber,
        Integer appearances,
        Integer goals,
        Integer assists,
        boolean current,
        VerificationStatus verificationStatus
) {
}
