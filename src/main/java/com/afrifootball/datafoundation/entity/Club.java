package com.afrifootball.datafoundation.entity;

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
 * Empty in production until real clubs are imported (see V5). Dev profile seeds it with
 * is_synthetic=true rows; names may echo real African football entities for realism.
 */
@Entity
@Table(name = "club")
@Getter
@Setter
public class Club extends ProvenanceAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "short_name")
    private String shortName;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "country_id", nullable = false)
    private Country country;

    private String city;

    @Column(name = "founded_year")
    private Short foundedYear;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "normalized_name", insertable = false, updatable = false)
    private String normalizedName;
}
