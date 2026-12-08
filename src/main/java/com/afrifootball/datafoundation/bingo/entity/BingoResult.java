package com.afrifootball.datafoundation.bingo.entity;

import java.time.Instant;
import java.util.UUID;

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
 * Immutable, pre-aggregated summary written once when a session finishes (see V26).
 * {@code challengeId}/{@code participantId} are denormalized from the session on purpose -
 * a future leaderboard reads this table directly, filtered/sorted by exactly those two
 * columns plus {@code totalScore} (see idx_bingo_result_challenge_score).
 */
@Entity
@Table(name = "bingo_result")
@Getter
@Setter
public class BingoResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private BingoGameSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "challenge_id", nullable = false)
    private BingoChallenge challenge;

    @Column(name = "participant_id", nullable = false)
    private UUID participantId;

    @Column(name = "correct_count", nullable = false)
    private int correctCount;

    @Column(name = "total_cells", nullable = false)
    private int totalCells;

    @Column(name = "total_score", nullable = false)
    private int totalScore;

    @Column(name = "completed_at", nullable = false)
    private Instant completedAt;

    @Column(name = "duration_seconds")
    private Integer durationSeconds;
}
