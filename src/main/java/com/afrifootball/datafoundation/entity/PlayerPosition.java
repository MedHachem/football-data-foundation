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

/** Static football position taxonomy (see V3, V20) - not mock data. */
@Entity
@Table(name = "player_position")
@Getter
@Setter
public class PlayerPosition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 10)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String category;

    @Column(name = "display_order", nullable = false)
    private short displayOrder;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;
}
