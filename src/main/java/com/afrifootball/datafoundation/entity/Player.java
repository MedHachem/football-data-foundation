package com.afrifootball.datafoundation.entity;

import java.time.LocalDate;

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
 * Empty in production until real players are imported (see V9). Dev profile seeds ~300
 * fictional players with synthetic career records - see {@code seed/dev/README.md}.
 *
 * <p>{@code dateOfBirth} and {@code primaryPosition} are nullable: incomplete historical
 * records are an explicit, expected case this schema supports, not an error state.
 */
@Entity
@Table(name = "player")
@Getter
@Setter
public class Player extends ProvenanceAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "last_name", nullable = false)
    private String lastName;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    @Column(name = "date_of_birth_confidence", nullable = false, length = 20)
    private DateConfidence dateOfBirthConfidence;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Gender gender;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nationality_country_id", nullable = false)
    private Country nationality;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "secondary_nationality_country_id")
    private Country secondaryNationality;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "primary_position_id")
    private PlayerPosition primaryPosition;

    @Column(name = "height_cm")
    private Short heightCm;

    @Column(name = "is_retired", nullable = false)
    private boolean retired;

    @Column(name = "death_date")
    private LocalDate deathDate;

    @Column(name = "normalized_name", insertable = false, updatable = false)
    private String normalizedName;
}
