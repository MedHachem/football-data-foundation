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
 * One spell of a player at a club (see V11) - the historical backbone every game derives
 * "which club was player X at in season Y" from. The database enforces non-overlapping
 * spells per player via a GiST exclusion constraint, except LOAN spells, which are allowed
 * to overlap the parent-club registration they originate from.
 */
@Entity
@Table(name = "player_club_history")
@Getter
@Setter
public class PlayerClubHistory extends ProvenanceAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "club_id", nullable = false)
    private Club club;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "season_id")
    private Season season;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "start_date_confidence", nullable = false, length = 20)
    private DateConfidence startDateConfidence;

    @Enumerated(EnumType.STRING)
    @Column(name = "end_date_confidence", nullable = false, length = 20)
    private DateConfidence endDateConfidence;

    @Enumerated(EnumType.STRING)
    @Column(name = "transfer_type", nullable = false, length = 20)
    private TransferType transferType;

    @Column(name = "shirt_number")
    private Short shirtNumber;

    private Integer appearances;

    private Integer goals;

    private Integer assists;

    @Column(name = "is_current", nullable = false)
    private boolean current;

    private String notes;
}
