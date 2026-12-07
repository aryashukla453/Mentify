package com.mentify.entity;

import com.mentify.entity.enums.CommunicationMode;
import com.mentify.entity.enums.EducationLevel;
import jakarta.persistence.Column;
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
import java.util.HashSet;
import java.util.Set;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "mentee_profiles")
public class MenteeProfile extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "education_level", nullable = false, length = 25)
    private EducationLevel educationLevel = EducationLevel.UNDERGRADUATE;

    @Column(name = "year_of_study")
    private Integer yearOfStudy;

    @Column(name = "career_goals", length = 1000)
    private String careerGoals;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "mentee_interests",
            joinColumns = @JoinColumn(name = "mentee_profile_id"),
            inverseJoinColumns = @JoinColumn(name = "skill_id"))
    private Set<Skill> interests = new HashSet<>();

    /** Skills the mentee already has (compared with mentor skills: "common ground"). */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "mentee_skills",
            joinColumns = @JoinColumn(name = "mentee_profile_id"),
            inverseJoinColumns = @JoinColumn(name = "skill_id"))
    private Set<Skill> skills = new HashSet<>();

    @Column(length = 150)
    private String institution;

    /** Free text: what the mentee wants help with. */
    @Column(name = "mentorship_needs", length = 1000)
    private String mentorshipNeeds;

    /** Area (career field) in which mentorship is required. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_category_id")
    private Category targetCategory;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "preferred_communication", nullable = false, length = 10)
    private CommunicationMode preferredCommunication = CommunicationMode.ANY;

    protected MenteeProfile() {
    }

    public MenteeProfile(User user) {
        this.user = user;
    }

    public User getUser() { return user; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public EducationLevel getEducationLevel() { return educationLevel; }
    public void setEducationLevel(EducationLevel educationLevel) { this.educationLevel = educationLevel; }
    public Integer getYearOfStudy() { return yearOfStudy; }
    public void setYearOfStudy(Integer yearOfStudy) { this.yearOfStudy = yearOfStudy; }
    public String getCareerGoals() { return careerGoals; }
    public void setCareerGoals(String careerGoals) { this.careerGoals = careerGoals; }
    public Set<Skill> getInterests() { return interests; }
    public void setInterests(Set<Skill> interests) { this.interests = interests; }
    public Set<Skill> getSkills() { return skills; }
    public void setSkills(Set<Skill> skills) { this.skills = skills; }
    public String getInstitution() { return institution; }
    public void setInstitution(String institution) { this.institution = institution; }
    public String getMentorshipNeeds() { return mentorshipNeeds; }
    public void setMentorshipNeeds(String mentorshipNeeds) { this.mentorshipNeeds = mentorshipNeeds; }
    public Category getTargetCategory() { return targetCategory; }
    public void setTargetCategory(Category targetCategory) { this.targetCategory = targetCategory; }
    public CommunicationMode getPreferredCommunication() { return preferredCommunication; }
    public void setPreferredCommunication(CommunicationMode mode) { this.preferredCommunication = mode; }
}
