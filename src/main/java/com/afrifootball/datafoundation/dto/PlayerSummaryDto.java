package com.afrifootball.datafoundation.dto;

import com.afrifootball.datafoundation.entity.VerificationStatus;

/** Lightweight player projection for search results and listings - never the full career. */
public record PlayerSummaryDto(
        Long id,
        String firstName,
        String lastName,
        String displayName,
        String nationalityIso3,
        String nationalityName,
        String positionCode,
        String positionName,
        boolean retired,
        boolean synthetic,
        VerificationStatus verificationStatus
) {
}
