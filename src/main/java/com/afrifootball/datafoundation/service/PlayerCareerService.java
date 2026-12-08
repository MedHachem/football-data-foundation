package com.afrifootball.datafoundation.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.afrifootball.datafoundation.dto.ClubHistoryEntryDto;
import com.afrifootball.datafoundation.dto.CompetitionParticipationDto;
import com.afrifootball.datafoundation.dto.PlayerCareerDto;
import com.afrifootball.datafoundation.dto.PlayerDetailDto;
import com.afrifootball.datafoundation.dto.PlayerDtoMapper;
import com.afrifootball.datafoundation.dto.TrophyDto;
import com.afrifootball.datafoundation.entity.Player;
import com.afrifootball.datafoundation.entity.PlayerAlias;
import com.afrifootball.datafoundation.entity.PlayerClubHistory;
import com.afrifootball.datafoundation.entity.PlayerCompetitionParticipation;
import com.afrifootball.datafoundation.entity.PlayerTrophy;
import com.afrifootball.datafoundation.exception.NotFoundException;
import com.afrifootball.datafoundation.repository.PlayerAliasRepository;
import com.afrifootball.datafoundation.repository.PlayerClubHistoryRepository;
import com.afrifootball.datafoundation.repository.PlayerCompetitionParticipationRepository;
import com.afrifootball.datafoundation.repository.PlayerRepository;
import com.afrifootball.datafoundation.repository.PlayerTrophyRepository;

/**
 * Builds a player's career timeline: detail, club history, competition participation and
 * trophies. {@link #getCareer} returns all four together (five queries total, each with
 * its own {@code @EntityGraph}-annotated repository method - not one query per row); the
 * focused {@code get*} methods return one slice each with just that slice's query (plus a
 * cheap existence check), for callers that only need part of the picture.
 *
 * <p>Handles incomplete records (missing dates, missing season, missing position) by
 * simply passing the nulls through to the DTO - the caller decides how to render "unknown".
 */
@Service
public class PlayerCareerService {

    private final PlayerRepository playerRepository;
    private final PlayerAliasRepository aliasRepository;
    private final PlayerClubHistoryRepository clubHistoryRepository;
    private final PlayerCompetitionParticipationRepository participationRepository;
    private final PlayerTrophyRepository trophyRepository;

    public PlayerCareerService(PlayerRepository playerRepository, PlayerAliasRepository aliasRepository,
                                PlayerClubHistoryRepository clubHistoryRepository,
                                PlayerCompetitionParticipationRepository participationRepository,
                                PlayerTrophyRepository trophyRepository) {
        this.playerRepository = playerRepository;
        this.aliasRepository = aliasRepository;
        this.clubHistoryRepository = clubHistoryRepository;
        this.participationRepository = participationRepository;
        this.trophyRepository = trophyRepository;
    }

    @Transactional(readOnly = true)
    public PlayerCareerDto getCareer(Long playerId) {
        PlayerDetailDto detail = loadDetail(playerId);

        List<ClubHistoryEntryDto> history = clubHistoryRepository.findByPlayer_IdOrderByStartDateAsc(playerId)
                .stream().map(this::toHistoryEntry).toList();

        List<CompetitionParticipationDto> participations = participationRepository
                .findByPlayer_IdOrderByCompetitionSeason_Season_StartDateAsc(playerId)
                .stream().map(this::toParticipation).toList();

        List<TrophyDto> trophies = trophyRepository.findByPlayer_IdOrderByAwardedDateAsc(playerId)
                .stream().map(this::toTrophy).toList();

        return new PlayerCareerDto(detail, history, participations, trophies);
    }

    /** Player detail alone (no history/participations/trophies) - for a lightweight "get player" lookup. */
    @Transactional(readOnly = true)
    public PlayerDetailDto getPlayerDetail(Long playerId) {
        return loadDetail(playerId);
    }

    /** Club history alone - the "career history" (clubs played for over time) view. */
    @Transactional(readOnly = true)
    public List<ClubHistoryEntryDto> getClubHistory(Long playerId) {
        requirePlayerExists(playerId);
        return clubHistoryRepository.findByPlayer_IdOrderByStartDateAsc(playerId)
                .stream().map(this::toHistoryEntry).toList();
    }

    /** Competition participation alone - the "competition history" view. */
    @Transactional(readOnly = true)
    public List<CompetitionParticipationDto> getCompetitionParticipations(Long playerId) {
        requirePlayerExists(playerId);
        return participationRepository.findByPlayer_IdOrderByCompetitionSeason_Season_StartDateAsc(playerId)
                .stream().map(this::toParticipation).toList();
    }

    /** Trophies alone. */
    @Transactional(readOnly = true)
    public List<TrophyDto> getTrophies(Long playerId) {
        requirePlayerExists(playerId);
        return trophyRepository.findByPlayer_IdOrderByAwardedDateAsc(playerId)
                .stream().map(this::toTrophy).toList();
    }

    private PlayerDetailDto loadDetail(Long playerId) {
        Player player = playerRepository.findById(playerId)
                .orElseThrow(() -> new NotFoundException("Player not found: " + playerId));
        List<String> aliases = aliasRepository.findByPlayer_Id(playerId).stream()
                .map(PlayerAlias::getAliasName)
                .toList();
        return PlayerDtoMapper.toDetail(player, aliases);
    }

    private void requirePlayerExists(Long playerId) {
        if (!playerRepository.existsById(playerId)) {
            throw new NotFoundException("Player not found: " + playerId);
        }
    }

    private ClubHistoryEntryDto toHistoryEntry(PlayerClubHistory h) {
        return new ClubHistoryEntryDto(
                h.getClub().getId(),
                h.getClub().getName(),
                h.getClub().getCountry().getIso3Code(),
                h.getSeason() != null ? h.getSeason().getName() : null,
                h.getStartDate(),
                h.getEndDate(),
                h.getStartDateConfidence(),
                h.getEndDateConfidence(),
                h.getTransferType(),
                h.getShirtNumber() != null ? h.getShirtNumber().intValue() : null,
                h.getAppearances(),
                h.getGoals(),
                h.getAssists(),
                h.isCurrent(),
                h.getVerificationStatus());
    }

    private CompetitionParticipationDto toParticipation(PlayerCompetitionParticipation p) {
        boolean clubSide = p.getClub() != null;
        return new CompetitionParticipationDto(
                p.getCompetitionSeason().getCompetition().getId(),
                p.getCompetitionSeason().getCompetition().getName(),
                p.getCompetitionSeason().getSeason().getName(),
                clubSide ? "CLUB" : "COUNTRY",
                clubSide ? p.getClub().getName() : p.getCountry().getName(),
                p.getAppearances(),
                p.getGoals(),
                p.getAssists(),
                p.getMinutesPlayed(),
                p.getVerificationStatus());
    }

    private TrophyDto toTrophy(PlayerTrophy t) {
        String teamName = t.getClub() != null ? t.getClub().getName() : (t.getCountry() != null ? t.getCountry().getName() : null);
        return new TrophyDto(
                t.getCompetitionSeason().getCompetition().getName(),
                t.getCompetitionSeason().getSeason().getName(),
                t.getTrophyType(),
                teamName,
                t.getAwardName(),
                t.getAwardedDate(),
                t.getVerificationStatus());
    }
}
