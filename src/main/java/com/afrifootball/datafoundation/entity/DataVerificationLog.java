package com.afrifootball.datafoundation.entity;

import java.time.Instant;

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

/**
 * Append-only audit trail of verification_status changes (see V17). Deliberately
 * polymorphic (entityType/entityId, no FK) - this is a cross-cutting log, not a join path
 * any query relies on; the one intentional exception to "no polymorphic references" in
 * this schema.
 */
@Entity
@Table(name = "data_verification_log")
@Getter
@Setter
public class DataVerificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entity_type", nullable = false)
    private String entityType;

    @Column(name = "entity_id", nullable = false)
    private Long entityId;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 20)
    private VerificationStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 20)
    private VerificationStatus newStatus;

    @Column(name = "verified_by")
    private String verifiedBy;

    @Column(name = "verified_at", insertable = false, updatable = false)
    private Instant verifiedAt;

    private String note;
}
