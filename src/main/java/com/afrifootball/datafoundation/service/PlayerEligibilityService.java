package com.afrifootball.datafoundation.service;

import java.time.LocalDate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.afrifootball.datafoundation.dto.EligibilityResult;
import com.afrifootball.datafoundation.entity.Player;
import com.afrifootball.datafoundation.exception.NotFoundException;
import com.afrifootball.datafoundation.repository.PlayerClubHistoryRepository;
import com.afrifootball.datafoundation.repository.PlayerCompetitionParticipationRepository;
import com.afrifootball.datafoundation.repository.PlayerRepository;
import com.afrifootball.datafoundation.repository.PlayerTrophyRepository;

/**
 * Game-agnostic eligibility checks derived purely from the historical record - "did this
 * player play for this club on this date", "did this player appear in this competition
 * edition", "does this player hold this nationality". Each of the three games can build
 * its own rules (e.g. Contextinho's clue validation) on top of these without this service
 * knowing anything about any specific game.
 */
@Service
public class PlayerEligibilityService {

    private final PlayerRepository playerRepository;
    private final PlayerClubHistoryRepository clubHistoryRepository;
    private final PlayerCompetitionParticipationRepository participationRepository;
    private final PlayerTrophyRepository trophyRepository;

    public PlayerEligibilityService(PlayerRepository playerRepository,
                                     PlayerClubHistoryRepository clubHistoryRepository,
                                     PlayerCompetitionParticipationRepository participationRepository,
                                     PlayerTrophyRepository trophyRepository) {
        this.playerRepository = playerRepository;
        this.clubHistoryRepository = clubHistoryRepository;
        this.participationRepository = participationRepository;
        this.trophyRepository = trophyRepository;
    }

    @Transactional(readOnly = true)
    public EligibilityResult checkClubEligibility(Long playerId, Long clubId, LocalDate onDate) {
        boolean was = clubHistoryRepository.wasPlayerAtClubOn(playerId, clubId, onDate);
        return was
                ? EligibilityResult.eligible("Player has a player_club_history record placing them at this club on " + onDate)
                : EligibilityResult.ineligible("No club history record places this player at this club on " + onDate);
    }

    @Transactional(readOnly = true)
    public EligibilityResult checkCompetitionEligibility(Long playerId, Long competitionSeasonId) {
        boolean participated = participationRepository.existsByPlayerAndCompetitionSeason(playerId, competitionSeasonId);
        return participated
                ? EligibilityResult.eligible("Player has a participation record for this competition edition")
                : EligibilityResult.ineligible("No participation record found for this competition edition");
    }

    @Transactional(readOnly = true)
    public EligibilityResult checkNationalityEligibility(Long playerId, Long countryId) {
        Player player = playerRepository.findById(playerId)
                .orElseThrow(() -> new NotFoundException("Player not found: " + playerId));

        if (player.getNationality().getId().equals(countryId)) {
            return EligibilityResult.eligible("Matches primary nationality");
        }
        if (player.getSecondaryNationality() != null && player.getSecondaryNationality().getId().equals(countryId)) {
            return EligibilityResult.eligible("Matches secondary (dual) nationality");
        }
        return EligibilityResult.ineligible("Player holds neither primary nor secondary nationality for this country");
    }

    /**
     * Unlike {@link #checkClubEligibility}, not date-pointed - "has this player ever been
     * registered at this club", any spell, any date. Added for Football Bingo's CLUB
     * category, but deliberately general: any future feature asking "has this player ever
     * played for X" (not "on this specific date") belongs here too.
     */
    @Transactional(readOnly = true)
    public EligibilityResult checkClubHistoryEligibility(Long playerId, Long clubId) {
        boolean everAtClub = clubHistoryRepository.existsByPlayerAndClub(playerId, clubId);
        return everAtClub
                ? EligibilityResult.eligible("Player has a player_club_history record for this club")
                : EligibilityResult.ineligible("No player_club_history record places this player at this club");
    }

    /**
     * Unlike {@link #checkCompetitionEligibility}, not edition-pointed - "has this player
     * participated in any edition of this competition" (e.g. "the Champions League", not
     * "the Champions League 2023/2024 specifically").
     */
    @Transactional(readOnly = true)
    public EligibilityResult checkCompetitionHistoryEligibility(Long playerId, Long competitionId) {
        boolean everParticipated = participationRepository.existsByPlayerAndCompetition(playerId, competitionId);
        return everParticipated
                ? EligibilityResult.eligible("Player has a participation record in some edition of this competition")
                : EligibilityResult.ineligible("No participation record in any edition of this competition");
    }

    /** Has this player won a trophy or individual award in any edition of this competition. */
    @Transactional(readOnly = true)
    public EligibilityResult checkTrophyEligibility(Long playerId, Long competitionId) {
        boolean wonSomething = trophyRepository.existsByPlayerAndCompetition(playerId, competitionId);
        return wonSomething
                ? EligibilityResult.eligible("Player has a trophy/award record in some edition of this competition")
                : EligibilityResult.ineligible("No trophy/award record in any edition of this competition");
    }

    /** Does this player primarily play this position. */
    @Transactional(readOnly = true)
    public EligibilityResult checkPositionEligibility(Long playerId, String positionCode) {
        Player player = playerRepository.findById(playerId)
                .orElseThrow(() -> new NotFoundException("Player not found: " + playerId));

        if (player.getPrimaryPosition() != null && player.getPrimaryPosition().getCode().equals(positionCode)) {
            return EligibilityResult.eligible("Matches primary position");
        }
        return EligibilityResult.ineligible("Player's primary position does not match (or is unknown)");
    }
}
