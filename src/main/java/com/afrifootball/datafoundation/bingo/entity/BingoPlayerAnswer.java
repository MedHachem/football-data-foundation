package com.afrifootball.datafoundation.bingo.entity;

import java.time.Instant;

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

import com.afrifootball.datafoundation.entity.Player;

/**
 * One submitted guess for one cell (see V25). A row only ever exists here for a submission
 * that passed every precondition - an invalid submission (nonexistent player, already-used
 * player/cell, expired challenge, verification-status policy failure) is rejected before
 * insert and never consumes a slot; {@link #isCorrect} distinguishes a valid-but-wrong guess
 * (persisted, 0 points) from that rejection.
 */
@Entity
@Table(name = "bingo_player_answer")
@Getter
@Setter
public class BingoPlayerAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private BingoGameSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cell_id", nullable = false)
    private BingoCell cell;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Column(name = "is_correct", nullable = false)
    private boolean correct;

    @Column(name = "points_awarded", nullable = false)
    private int pointsAwarded;

    // Set explicitly by BingoAnswerService at creation (not insertable=false/DB-default-only
    // like most audit timestamps in this codebase) - the response DTO needs it immediately,
    // without a reload round-trip.
    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;
}
