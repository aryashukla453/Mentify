package com.mentify.dto;

import java.util.List;

/** Read-only mentee profile for the owner's own pages and JSON. */
public class MenteeProfileView {

    private final Long id;
    private final String fullName;
    private final String educationLevel;
    private final String institution;
    private final Integer yearOfStudy;
    private final String departmentName;
    private final String careerGoals;
    private final String mentorshipNeeds;
    private final String targetCategoryName;
    private final List<String> skills;
    private final List<String> interests;
    private final String preferredCommunication;
    private final int completeness;

    public MenteeProfileView(Long id, String fullName, String educationLevel, String institution,
                             Integer yearOfStudy, String departmentName, String careerGoals,
                             String mentorshipNeeds, String targetCategoryName, List<String> skills,
                             List<String> interests, String preferredCommunication, int completeness) {
        this.id = id;
        this.fullName = fullName;
        this.educationLevel = educationLevel;
        this.institution = institution;
        this.yearOfStudy = yearOfStudy;
        this.departmentName = departmentName;
        this.careerGoals = careerGoals;
        this.mentorshipNeeds = mentorshipNeeds;
        this.targetCategoryName = targetCategoryName;
        this.skills = skills;
        this.interests = interests;
        this.preferredCommunication = preferredCommunication;
        this.completeness = completeness;
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEducationLevel() { return educationLevel; }
    public String getInstitution() { return institution; }
    public Integer getYearOfStudy() { return yearOfStudy; }
    public String getDepartmentName() { return departmentName; }
    public String getCareerGoals() { return careerGoals; }
    public String getMentorshipNeeds() { return mentorshipNeeds; }
    public String getTargetCategoryName() { return targetCategoryName; }
    public List<String> getSkills() { return skills; }
    public List<String> getInterests() { return interests; }
    public String getPreferredCommunication() { return preferredCommunication; }
    public int getCompleteness() { return completeness; }
}
