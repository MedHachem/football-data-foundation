package com.afrifootball.datafoundation.entity;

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

/** Nickname / alternate spelling / transliteration for a player (see V10). Feeds search and PlayerSimilarityService. */
@Entity
@Table(name = "player_alias")
@Getter
@Setter
public class PlayerAlias extends LightProvenance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Column(name = "alias_name", nullable = false)
    private String aliasName;

    @Enumerated(EnumType.STRING)
    @Column(name = "alias_type", nullable = false, length = 20)
    private AliasType aliasType;

    private String locale;

    @Column(name = "is_primary", nullable = false)
    private boolean primary;

    @Column(name = "normalized_alias", insertable = false, updatable = false)
    private String normalizedAlias;
}
