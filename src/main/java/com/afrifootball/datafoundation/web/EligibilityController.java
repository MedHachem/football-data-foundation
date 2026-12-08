package com.afrifootball.datafoundation.web;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.afrifootball.datafoundation.dto.EligibilityResult;
import com.afrifootball.datafoundation.service.PlayerEligibilityService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;

/**
 * Exposes {@link PlayerEligibilityService}'s game-agnostic eligibility checks over HTTP.
 * Each check is a pure read derived from the historical record - nothing here is specific
 * to Football Bingo, Contextinho or Possession Play; any of the three can call these to
 * validate a clue or a game rule against the real data.
 */
@RestController
@RequestMapping("/api/v1/players/{playerId}/eligibility")
@Validated
@Tag(name = "Eligibility")
public class EligibilityController {

    private final PlayerEligibilityService eligibilityService;

    public EligibilityController(PlayerEligibilityService eligibilityService) {
        this.eligibilityService = eligibilityService;
    }

    @Operation(summary = "Was this player registered at this club on this date?")
    @GetMapping("/club")
    public EligibilityResult checkClub(@PathVariable @Positive Long playerId,
                                        @RequestParam @Positive Long clubId,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate onDate) {
        return eligibilityService.checkClubEligibility(playerId, clubId, onDate);
    }

    @Operation(summary = "Did this player participate in this competition edition?")
    @GetMapping("/competition")
    public EligibilityResult checkCompetition(@PathVariable @Positive Long playerId,
                                               @RequestParam @Positive Long competitionSeasonId) {
        return eligibilityService.checkCompetitionEligibility(playerId, competitionSeasonId);
    }

    @Operation(summary = "Does this player hold this nationality (primary or secondary)?")
    @GetMapping("/nationality")
    public EligibilityResult checkNationality(@PathVariable @Positive Long playerId,
                                               @RequestParam @Positive Long countryId) {
        return eligibilityService.checkNationalityEligibility(playerId, countryId);
    }
}
