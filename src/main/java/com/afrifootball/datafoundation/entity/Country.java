package com.afrifootball.datafoundation.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Real ISO-3166 reference data (see V2, V20) - not mock data, never profile-gated. */
@Entity
@Table(name = "country")
@Getter
@Setter
public class Country {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "iso3_code", nullable = false, length = 3)
    private String iso3Code;

    @Column(name = "iso2_code", nullable = false, length = 2)
    private String iso2Code;

    @Column(nullable = false)
    private String name;

    private String confederation;

    @Column(name = "sub_region")
    private String subRegion;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;
}
