package com.afrifootball.datafoundation.bingo.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record SubmitAnswerRequest(
        @NotNull UUID participantId,
        @NotNull @Positive Long cellId,
        @NotNull @Positive Long playerId
) {
}
