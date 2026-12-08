package com.afrifootball.datafoundation.entity;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * A trophy or individual award won by a player, always tied to a competition edition (see
 * V13). TEAM_COMPETITION trophies need a "won it with" context - club for club
 * competitions, country for national-team competitions - mirroring
 * {@link PlayerCompetitionParticipation}'s club/country split.
 */
@Entity
@Table(name = "player_trophy")
@Getter
@Setter
public class PlayerTrophy extends ProvenanceAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "competition_season_id", nullable = false)
    private CompetitionSeason competitionSeason;

    @Enumerated(EnumType.STRING)
    @Column(name = "trophy_type", nullable = false, length = 20)
    private TrophyType trophyType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "club_id")
    private Club club;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "country_id")
    private Country country;

    @Column(name = "award_name")
    private String awardName;

    @Column(name = "awarded_date")
    private LocalDate awardedDate;
}
