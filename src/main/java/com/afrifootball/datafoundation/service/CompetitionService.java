package com.afrifootball.datafoundation.service;

import java.util.List;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.afrifootball.datafoundation.dto.CompetitionRefDto;
import com.afrifootball.datafoundation.dto.CompetitionSeasonDto;
import com.afrifootball.datafoundation.dto.PlayerDtoMapper;
import com.afrifootball.datafoundation.dto.PlayerSummaryDto;
import com.afrifootball.datafoundation.dto.TrophyDto;
import com.afrifootball.datafoundation.entity.Competition;
import com.afrifootball.datafoundation.entity.CompetitionSeason;
import com.afrifootball.datafoundation.entity.PlayerCompetitionParticipation;
import com.afrifootball.datafoundation.entity.PlayerTrophy;
import com.afrifootball.datafoundation.exception.NotFoundException;
import com.afrifootball.datafoundation.repository.CompetitionRepository;
import com.afrifootball.datafoundation.repository.CompetitionSeasonRepository;
import com.afrifootball.datafoundation.repository.PlayerCompetitionParticipationRepository;
import com.afrifootball.datafoundation.repository.PlayerTrophyRepository;

/** Read-only access to competitions, their editions (competition_season), participants and trophies. */
@Service
public class CompetitionService {

    private final CompetitionRepository competitionRepository;
    private final CompetitionSeasonRepository competitionSeasonRepository;
    private final PlayerCompetitionParticipationRepository participationRepository;
    private final PlayerTrophyRepository trophyRepository;

    public CompetitionService(CompetitionRepository competitionRepository,
                               CompetitionSeasonRepository competitionSeasonRepository,
                               PlayerCompetitionParticipationRepository participationRepository,
                               PlayerTrophyRepository trophyRepository) {
        this.competitionRepository = competitionRepository;
        this.competitionSeasonRepository = competitionSeasonRepository;
        this.participationRepository = participationRepository;
        this.trophyRepository = trophyRepository;
    }

    /** Competitions change rarely relative to how often they're read - cached accordingly. */
    @Cacheable("competitions")
    @Transactional(readOnly = true)
    public List<CompetitionRefDto> listCompetitions() {
        return competitionRepository.findAll().stream().map(this::toRef).toList();
    }

    @Transactional(readOnly = true)
    public CompetitionRefDto getCompetition(Long competitionId) {
        return competitionRepository.findById(competitionId)
                .map(this::toRef)
                .orElseThrow(() -> new NotFoundException("Competition not found: " + competitionId));
    }

    @Transactional(readOnly = true)
    public List<CompetitionSeasonDto> listEditions(Long competitionId) {
        return competitionSeasonRepository.findByCompetition_IdOrderBySeason_StartDateAsc(competitionId)
                .stream().map(this::toSeasonDto).toList();
    }

    @Transactional(readOnly = true)
    public CompetitionSeasonDto getEdition(Long competitionId, Long seasonId) {
        return competitionSeasonRepository.findByCompetition_IdAndSeason_Id(competitionId, seasonId)
                .map(this::toSeasonDto)
                .orElseThrow(() -> new NotFoundException(
                        "No edition of competition " + competitionId + " for season " + seasonId));
    }

    @Transactional(readOnly = true)
    public List<PlayerSummaryDto> listParticipants(Long competitionSeasonId) {
        return participationRepository.findByCompetitionSeason_Id(competitionSeasonId).stream()
                .map(PlayerCompetitionParticipation::getPlayer)
                .distinct()
                .map(PlayerDtoMapper::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TrophyDto> listTrophiesForEdition(Long competitionSeasonId) {
        return trophyRepository.findByCompetitionSeason_Id(competitionSeasonId).stream()
                .map(this::toTrophyDto)
                .toList();
    }

    /** A club's trophy cabinet, backed by idx_player_trophy_club_competition_season (V19). */
    @Transactional(readOnly = true)
    public List<TrophyDto> listClubTrophies(Long clubId) {
        return trophyRepository.findByClub_Id(clubId).stream().map(this::toTrophyDto).toList();
    }

    private CompetitionRefDto toRef(Competition c) {
        return new CompetitionRefDto(c.getId(), c.getName(), c.getShortName(), c.getType(),
                c.getCountry() != null ? c.getCountry().getIso3Code() : null);
    }

    private CompetitionSeasonDto toSeasonDto(CompetitionSeason cs) {
        return new CompetitionSeasonDto(cs.getId(), cs.getCompetition().getId(), cs.getCompetition().getName(),
                cs.getSeason().getName(), cs.getStartDate() != null ? cs.getStartDate() : cs.getSeason().getStartDate(),
                cs.getEndDate() != null ? cs.getEndDate() : cs.getSeason().getEndDate(), cs.isActive());
    }

    private TrophyDto toTrophyDto(PlayerTrophy t) {
        String teamName = t.getClub() != null ? t.getClub().getName() : (t.getCountry() != null ? t.getCountry().getName() : null);
        return new TrophyDto(t.getCompetitionSeason().getCompetition().getName(), t.getCompetitionSeason().getSeason().getName(),
                t.getTrophyType(), teamName, t.getAwardName(), t.getAwardedDate(), t.getVerificationStatus());
    }
}
