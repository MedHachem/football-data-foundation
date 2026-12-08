package com.afrifootball.datafoundation.entity;

import java.math.BigDecimal;
import java.time.Instant;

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
 * A candidate duplicate pair surfaced by PlayerSimilarityService (see V16). Not
 * provenance-tracked itself - it's a data-quality workflow record, not sourced football
 * data.
 */
@Entity
@Table(name = "player_duplicate_flag")
@Getter
@Setter
public class PlayerDuplicateFlag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id_a", nullable = false)
    private Player playerA;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id_b", nullable = false)
    private Player playerB;

    @Column(name = "similarity_score", nullable = false)
    private BigDecimal similarityScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "match_basis", nullable = false, length = 50)
    private DuplicateMatchBasis matchBasis;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DuplicateFlagStatus status;

    @Column(name = "reviewed_by")
    private String reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;
}
