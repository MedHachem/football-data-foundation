package com.afrifootball.datafoundation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
 * One player's participation in one competition edition, representing either a club (club
 * competitions) or a country (national-team competitions, e.g. AFCON) - see V12. Exactly
 * one of {@code club}/{@code country} is set; enforced by a DB CHECK constraint.
 */
@Entity
@Table(name = "player_competition_participation")
@Getter
@Setter
public class PlayerCompetitionParticipation extends ProvenanceAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "competition_season_id", nullable = false)
    private CompetitionSeason competitionSeason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "club_id")
    private Club club;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "country_id")
    private Country country;

    private Integer appearances;

    private Integer goals;

    private Integer assists;

    @Column(name = "minutes_played")
    private Integer minutesPlayed;
}
