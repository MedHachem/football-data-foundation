package com.afrifootball.datafoundation.dto;

import java.time.LocalDate;
import java.util.List;

import com.afrifootball.datafoundation.entity.DateConfidence;
import com.afrifootball.datafoundation.entity.Gender;
import com.afrifootball.datafoundation.entity.VerificationStatus;

public record PlayerDetailDto(
        Long id,
        String firstName,
        String lastName,
        String displayName,
        LocalDate dateOfBirth,
        DateConfidence dateOfBirthConfidence,
        Gender gender,
        String nationalityIso3,
        String nationalityName,
        String secondaryNationalityIso3,
        String positionCode,
        String positionName,
        Integer heightCm,
        boolean retired,
        boolean synthetic,
        VerificationStatus verificationStatus,
        List<String> aliases
) {
}
