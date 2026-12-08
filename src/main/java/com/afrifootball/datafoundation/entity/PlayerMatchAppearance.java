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

/** Per-player match-level stats (see V15) - same scaffold-only status as {@link Match}. */
@Entity
@Table(name = "player_match_appearance")
@Getter
@Setter
public class PlayerMatchAppearance extends LightProvenance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "club_id", nullable = false)
    private Club club;

    @Column(nullable = false)
    private boolean started;

    @Column(name = "minutes_played")
    private Short minutesPlayed;

    @Column(nullable = false)
    private short goals;

    @Column(nullable = false)
    private short assists;

    @Column(name = "yellow_cards", nullable = false)
    private short yellowCards;

    @Column(name = "red_card", nullable = false)
    private boolean redCard;
}
