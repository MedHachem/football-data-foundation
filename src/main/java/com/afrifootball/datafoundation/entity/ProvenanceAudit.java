package com.afrifootball.datafoundation.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

/**
 * Shared provenance/audit columns for every entity-data table (club, competition, season,
 * player, and their historical relationships). Reference/taxonomy tables (country,
 * player_position, data_source) do NOT extend this - they are real static data in every
 * environment, not subject to mock/verification tracking.
 *
 * <p>{@code isSynthetic} and {@code verificationStatus} are deliberately independent axes
 * - see the comment on {@code player.is_synthetic} in V9. {@code createdAt}/{@code
 * updatedAt} are owned by the database (default/trigger - see V1's {@code set_updated_at}
 * function), hence {@code insertable = false, updatable = false}: Hibernate never writes
 * them, so the in-memory value may be stale until the entity is reloaded after a write.
 */
@MappedSuperclass
@Getter
@Setter
public abstract class ProvenanceAudit {

    @Column(name = "is_synthetic", nullable = false)
    private boolean synthetic;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "data_source_id", nullable = false)
    private DataSource dataSource;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 20)
    private VerificationStatus verificationStatus;

    @Column(name = "verified_by")
    private String verifiedBy;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private int version;
}
