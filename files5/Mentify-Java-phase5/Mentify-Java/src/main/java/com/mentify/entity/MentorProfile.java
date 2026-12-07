package com.mentify.entity;

import com.mentify.entity.enums.CommunicationMode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "mentor_profiles")
public class MentorProfile extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "job_title", nullable = false, length = 100)
    private String jobTitle;

    @Column(nullable = false, length = 100)
    private String company;

    @Column(length = 2000)
    private String bio;

    @Column(length = 150)
    private String qualification;

    @Column(name = "years_experience", nullable = false)
    private int yearsExperience;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "mentor_skills",
            joinColumns = @JoinColumn(name = "mentor_profile_id"),
            inverseJoinColumns = @JoinColumn(name = "skill_id"))
    private Set<Skill> skills = new HashSet<>();

    @OneToMany(mappedBy = "mentor", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Availability> availability = new ArrayList<>();

    @Column(name = "avg_rating", nullable = false, precision = 3, scale = 2)
    private BigDecimal avgRating = BigDecimal.ZERO;

    @Column(name = "review_count", nullable = false)
    private int reviewCount = 0;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "preferred_communication", nullable = false, length = 10)
    private CommunicationMode preferredCommunication = CommunicationMode.ANY;

    @Column(name = "accepting_requests", nullable = false)
    private boolean acceptingRequests = true;

    protected MentorProfile() {
    }

    public MentorProfile(User user, String jobTitle, String company, int yearsExperience) {
        this.user = user;
        this.jobTitle = jobTitle;
        this.company = company;
        this.yearsExperience = yearsExperience;
    }

    public User getUser() { return user; }
    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }
    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public String getQualification() { return qualification; }
    public void setQualification(String qualification) { this.qualification = qualification; }
    public int getYearsExperience() { return yearsExperience; }
    public void setYearsExperience(int yearsExperience) { this.yearsExperience = yearsExperience; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public Set<Skill> getSkills() { return skills; }
    public void setSkills(Set<Skill> skills) { this.skills = skills; }
    public List<Availability> getAvailability() { return availability; }
    public BigDecimal getAvgRating() { return avgRating; }
    public void setAvgRating(BigDecimal avgRating) { this.avgRating = avgRating; }
    public int getReviewCount() { return reviewCount; }
    public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }
    public CommunicationMode getPreferredCommunication() { return preferredCommunication; }
    public void setPreferredCommunication(CommunicationMode mode) { this.preferredCommunication = mode; }
    public boolean isAcceptingRequests() { return acceptingRequests; }
    public void setAcceptingRequests(boolean acceptingRequests) { this.acceptingRequests = acceptingRequests; }

    /** Keeps both sides of the one-to-many relationship in sync. */
    public void addAvailability(Availability slot) {
        availability.add(slot);
        slot.setMentor(this);
    }
}
