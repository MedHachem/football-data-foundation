package com.afrifootball.datafoundation.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

/**
 * Minimal provenance for tables that don't carry a verification workflow of their own
 * (player_alias, player_match_appearance): just where the row came from and whether it's
 * synthetic. See {@link ProvenanceAudit} for the fuller version used by entity tables.
 */
@MappedSuperclass
@Getter
@Setter
public abstract class LightProvenance {

    @Column(name = "is_synthetic", nullable = false)
    private boolean synthetic;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "data_source_id", nullable = false)
    private DataSource dataSource;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;
}
