package com.afrifootball.datafoundation.web;

import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.afrifootball.datafoundation.dto.CompetitionRefDto;
import com.afrifootball.datafoundation.dto.CompetitionSeasonDto;
import com.afrifootball.datafoundation.dto.PlayerSummaryDto;
import com.afrifootball.datafoundation.service.CompetitionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;

/** Read-only competition endpoints: competitions, their editions (competition_season) and each edition's participants. */
@RestController
@RequestMapping("/api/v1/competitions")
@Validated
@Tag(name = "Competitions")
public class CompetitionController {

    private final CompetitionService competitionService;

    public CompetitionController(CompetitionService competitionService) {
        this.competitionService = competitionService;
    }

    @Operation(summary = "List all competitions")
    @GetMapping
    public List<CompetitionRefDto> list() {
        return competitionService.listCompetitions();
    }

    @Operation(summary = "Get a competition's detail")
    @GetMapping("/{id}")
    public CompetitionRefDto getDetail(@PathVariable @Positive Long id) {
        return competitionService.getCompetition(id);
    }

    @Operation(summary = "List a competition's editions (one per season it has run)")
    @GetMapping("/{id}/seasons")
    public List<CompetitionSeasonDto> listSeasons(@PathVariable @Positive Long id) {
        return competitionService.listEditions(id);
    }

    @Operation(summary = "List the players who participated in a specific competition edition")
    @GetMapping("/{id}/seasons/{seasonId}/participants")
    public List<PlayerSummaryDto> listParticipants(@PathVariable @Positive Long id,
                                                    @PathVariable @Positive Long seasonId) {
        CompetitionSeasonDto edition = competitionService.getEdition(id, seasonId);
        return competitionService.listParticipants(edition.id());
    }
}
