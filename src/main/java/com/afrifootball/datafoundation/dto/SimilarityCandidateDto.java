package com.afrifootball.datafoundation.dto;

public record SimilarityCandidateDto(
        Long playerId,
        String displayName,
        double similarityScore
) {
}
