package com.afrifootball.datafoundation.web;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.afrifootball.datafoundation.dto.ClubHistoryEntryDto;
import com.afrifootball.datafoundation.dto.CompetitionParticipationDto;
import com.afrifootball.datafoundation.dto.PlayerAutocompleteResultDto;
import com.afrifootball.datafoundation.dto.PlayerDetailDto;
import com.afrifootball.datafoundation.dto.PlayerSearchCriteria;
import com.afrifootball.datafoundation.dto.PlayerSummaryDto;
import com.afrifootball.datafoundation.dto.TrophyDto;
import com.afrifootball.datafoundation.service.PlayerCareerService;
import com.afrifootball.datafoundation.service.PlayerSearchService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import java.util.List;

/**
 * Read-only player endpoints. No JPA entity ever leaves this class - every response is one
 * of the existing service-layer DTOs, unchanged from what {@link PlayerSearchService} and
 * {@link PlayerCareerService} already return.
 */
@RestController
@RequestMapping("/api/v1/players")
@Validated
@Tag(name = "Players")
public class PlayerController {

    private final PlayerSearchService searchService;
    private final PlayerCareerService careerService;

    public PlayerController(PlayerSearchService searchService, PlayerCareerService careerService) {
        this.searchService = searchService;
        this.careerService = careerService;
    }

    @Operation(summary = "Search players", description =
            "Filter by name, nationality, position, club, competition and/or verification status. "
            + "Page size is capped at " + PageResponse.MAX_PAGE_SIZE + ".")
    @GetMapping
    public PageResponse<PlayerSummaryDto> search(
            @Valid @ModelAttribute PlayerSearchCriteria criteria,
            @PageableDefault(sort = "id") Pageable pageable) {
        return PageResponse.from(searchService.search(criteria, PageResponse.capPageSize(pageable)));
    }

    @Operation(summary = "Autocomplete player names by prefix")
    @GetMapping("/autocomplete")
    public List<PlayerAutocompleteResultDto> autocomplete(
            @RequestParam(defaultValue = "") String prefix,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int limit) {
        return searchService.autocomplete(prefix, limit);
    }

    @Operation(summary = "Get a player's detail")
    @GetMapping("/{id}")
    public PlayerDetailDto getDetail(@PathVariable @Positive Long id) {
        return careerService.getPlayerDetail(id);
    }

    @Operation(summary = "Get a player's club career history")
    @GetMapping("/{id}/career")
    public List<ClubHistoryEntryDto> getCareer(@PathVariable @Positive Long id) {
        return careerService.getClubHistory(id);
    }

    @Operation(summary = "Get a player's competition participation history")
    @GetMapping("/{id}/competitions")
    public List<CompetitionParticipationDto> getCompetitions(@PathVariable @Positive Long id) {
        return careerService.getCompetitionParticipations(id);
    }

    @Operation(summary = "Get a player's trophies and individual awards")
    @GetMapping("/{id}/trophies")
    public List<TrophyDto> getTrophies(@PathVariable @Positive Long id) {
        return careerService.getTrophies(id);
    }
}
