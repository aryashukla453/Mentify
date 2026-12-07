package com.mentify.entity;

import com.mentify.entity.enums.CareerGoal;
import com.mentify.entity.enums.ExperienceLevel;
import com.mentify.entity.enums.TimeBand;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * The mentee's Skill and Career Assessment (shown in the approved synopsis architecture).
 * Its answers are first-class inputs of the matching engine: target skills, target field,
 * current level, career goal and preferred days / time of day.
 * One assessment per mentee; retaking it replaces the previous answers.
 */
@Entity
@Table(name = "career_assessments")
public class CareerAssessment extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mentee_profile_id", nullable = false, unique = true)
    private MenteeProfile menteeProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_category_id")
    private Category targetCategory;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "career_goal", nullable = false, length = 25)
    private CareerGoal careerGoal;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "current_level", nullable = false, length = 15)
    private ExperienceLevel currentLevel;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "assessment_target_skills",
            joinColumns = @JoinColumn(name = "assessment_id"),
            inverseJoinColumns = @JoinColumn(name = "skill_id"))
    private Set<Skill> targetSkills = new HashSet<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "assessment_preferred_days",
            joinColumns = @JoinColumn(name = "assessment_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", length = 12)
    private Set<DayOfWeek> preferredDays = new HashSet<>();

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "preferred_time_band", nullable = false, length = 12)
    private TimeBand preferredTimeBand = TimeBand.ANY;

    @Column(name = "completed_at", nullable = false)
    private LocalDateTime completedAt;

    protected CareerAssessment() {
    }

    public CareerAssessment(MenteeProfile menteeProfile, CareerGoal careerGoal, ExperienceLevel currentLevel) {
        this.menteeProfile = menteeProfile;
        this.careerGoal = careerGoal;
        this.currentLevel = currentLevel;
        this.completedAt = LocalDateTime.now();
    }

    public MenteeProfile getMenteeProfile() { return menteeProfile; }
    public Category getTargetCategory() { return targetCategory; }
    public void setTargetCategory(Category targetCategory) { this.targetCategory = targetCategory; }
    public CareerGoal getCareerGoal() { return careerGoal; }
    public void setCareerGoal(CareerGoal careerGoal) { this.careerGoal = careerGoal; }
    public ExperienceLevel getCurrentLevel() { return currentLevel; }
    public void setCurrentLevel(ExperienceLevel currentLevel) { this.currentLevel = currentLevel; }
    public Set<Skill> getTargetSkills() { return targetSkills; }
    public void setTargetSkills(Set<Skill> targetSkills) { this.targetSkills = targetSkills; }
    public Set<DayOfWeek> getPreferredDays() { return preferredDays; }
    public void setPreferredDays(Set<DayOfWeek> preferredDays) { this.preferredDays = preferredDays; }
    public TimeBand getPreferredTimeBand() { return preferredTimeBand; }
    public void setPreferredTimeBand(TimeBand preferredTimeBand) { this.preferredTimeBand = preferredTimeBand; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
}
