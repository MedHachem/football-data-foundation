package com.afrifootball.datafoundation.dto;

public record PlayerAutocompleteResultDto(
        Long id,
        String displayName,
        String nationalityIso3,
        String positionCode
) {
}
