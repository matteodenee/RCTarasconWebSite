package fr.rctarascon.platform.organization.internal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "season_team")
public class SeasonTeamEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "season_id", nullable = false, updatable = false)
    private SeasonEntity season;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "team_id", nullable = false, updatable = false)
    private TeamEntity team;

    @Column(name = "birth_year_min")
    private Short birthYearMin;

    @Column(name = "birth_year_max")
    private Short birthYearMax;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SeasonTeamEntity() {
    }

    public SeasonTeamEntity(
            SeasonEntity season,
            TeamEntity team,
            Short birthYearMin,
            Short birthYearMax,
            boolean active,
            Instant now) {
        this.season = season;
        this.team = team;
        this.birthYearMin = birthYearMin;
        this.birthYearMax = birthYearMax;
        this.active = active;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public SeasonEntity getSeason() {
        return season;
    }

    public TeamEntity getTeam() {
        return team;
    }

    public Short getBirthYearMin() {
        return birthYearMin;
    }

    public Short getBirthYearMax() {
        return birthYearMax;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void update(Short birthYearMin, Short birthYearMax, boolean active, Instant now) {
        this.birthYearMin = birthYearMin;
        this.birthYearMax = birthYearMax;
        this.active = active;
        this.updatedAt = now;
    }
}
