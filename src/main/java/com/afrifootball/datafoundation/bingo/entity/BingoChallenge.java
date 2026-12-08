package com.afrifootball.datafoundation.bingo.entity;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import com.afrifootball.datafoundation.entity.VerificationStatus;

/** One Football Bingo daily challenge - see V22 for the invariants this enforces at the DB level. */
@Entity
@Table(name = "bingo_challenge")
@Getter
@Setter
public class BingoChallenge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "challenge_date", nullable = false)
    private LocalDate challengeDate;

    @Column(name = "grid_size", nullable = false)
    private short gridSize = 4;

    @Enumerated(EnumType.STRING)
    @Column(name = "min_verification_status", nullable = false, length = 20)
    private VerificationStatus minVerificationStatus = VerificationStatus.VERIFIED;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;
}
