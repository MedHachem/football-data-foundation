package com.afrifootball.datafoundation.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Provenance catalogue (see V4, V20) - reference data; is_synthetic marks a source that only ever produces mock data. */
@Entity
@Table(name = "data_source")
@Getter
@Setter
public class DataSource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "source_type", nullable = false)
    private String sourceType;

    @Column(name = "is_synthetic", nullable = false)
    private boolean synthetic;

    @Column(name = "reliability_score")
    private BigDecimal reliabilityScore;

    private String url;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;
}
