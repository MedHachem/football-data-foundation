package com.afrifootball.datafoundation.bingo.entity;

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

import com.afrifootball.datafoundation.entity.Club;
import com.afrifootball.datafoundation.entity.Competition;
import com.afrifootball.datafoundation.entity.Country;
import com.afrifootball.datafoundation.entity.PlayerPosition;

/**
 * One of a challenge's 16 cells (see V23). Exactly one of club/country/competition/
 * primaryPosition is set, matching {@link #category} - this pairing is maintained entirely
 * by {@code BingoChallengeService} (the only writer of this table); see V23's comment for
 * why the database does not also enforce the category/FK pairing itself.
 */
@Entity
@Table(name = "bingo_cell")
@Getter
@Setter
public class BingoCell {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "challenge_id", nullable = false)
    private BingoChallenge challenge;

    @Column(name = "row_index", nullable = false)
    private short rowIndex;

    @Column(name = "col_index", nullable = false)
    private short colIndex;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private BingoCellCategory category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "club_id")
    private Club club;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "country_id")
    private Country country;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "competition_id")
    private Competition competition;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_position_id")
    private PlayerPosition playerPosition;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private BingoDifficulty difficulty;

    @Column(nullable = false)
    private int points;

    @Column(name = "prompt_text", nullable = false, length = 300)
    private String promptText;
}
