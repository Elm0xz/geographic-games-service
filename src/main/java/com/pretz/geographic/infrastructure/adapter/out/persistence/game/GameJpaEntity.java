package com.pretz.geographic.infrastructure.adapter.out.persistence.game;

import com.pretz.geographic.application.domain.model.ScoringSystem;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.ZoneId;

@Entity
@Table(name = "game")
public class GameJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "scoring_system", nullable = false)
    private ScoringSystem scoringSystem;

    @Column(name = "reset_timezone", nullable = false)
    private ZoneId resetTimezone;

    @Column(nullable = false)
    private boolean active;

    protected GameJpaEntity() {
    }

    public GameJpaEntity(String name, ScoringSystem scoringSystem, ZoneId resetTimezone) {
        this.name = name;
        this.scoringSystem = scoringSystem;
        this.resetTimezone = resetTimezone;
        this.active = true;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public ScoringSystem getScoringSystem() {
        return scoringSystem;
    }

    public ZoneId getResetTimezone() {
        return resetTimezone;
    }

    public boolean isActive() {
        return active;
    }

    public void deactivate() {
        this.active = false;
    }
}
