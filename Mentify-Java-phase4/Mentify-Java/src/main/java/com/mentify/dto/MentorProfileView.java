package com.mentify.dto;

import java.math.BigDecimal;
import java.util.List;

/** Read-only mentor profile for pages and JSON. Contains no e-mail or password data. */
public class MentorProfileView {

    private final Long id;
    private final String fullName;
    private final String jobTitle;
    private final String company;
    private final String bio;
    private final String qualification;
    private final int yearsExperience;
    private final Long departmentId;
    private final String departmentName;
    private final Long categoryId;
    private final String categoryName;
    private final List<String> skills;
    private final BigDecimal avgRating;
    private final int reviewCount;
    private final String preferredCommunication;
    private final boolean acceptingRequests;
    private final int completeness;

    public MentorProfileView(Long id, String fullName, String jobTitle, String company, String bio,
                             String qualification, int yearsExperience, Long departmentId, String departmentName,
                             Long categoryId, String categoryName, List<String> skills, BigDecimal avgRating,
                             int reviewCount, String preferredCommunication, boolean acceptingRequests,
                             int completeness) {
        this.id = id;
        this.fullName = fullName;
        this.jobTitle = jobTitle;
        this.company = company;
        this.bio = bio;
        this.qualification = qualification;
        this.yearsExperience = yearsExperience;
        this.departmentId = departmentId;
        this.departmentName = departmentName;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.skills = skills;
        this.avgRating = avgRating;
        this.reviewCount = reviewCount;
        this.preferredCommunication = preferredCommunication;
        this.acceptingRequests = acceptingRequests;
        this.completeness = completeness;
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getJobTitle() { return jobTitle; }
    public String getCompany() { return company; }
    public String getBio() { return bio; }
    public String getQualification() { return qualification; }
    public int getYearsExperience() { return yearsExperience; }
    public Long getDepartmentId() { return departmentId; }
    public String getDepartmentName() { return departmentName; }
    public Long getCategoryId() { return categoryId; }
    public String getCategoryName() { return categoryName; }
    public List<String> getSkills() { return skills; }
    public BigDecimal getAvgRating() { return avgRating; }
    public int getReviewCount() { return reviewCount; }
    public String getPreferredCommunication() { return preferredCommunication; }
    public boolean isAcceptingRequests() { return acceptingRequests; }
    public int getCompleteness() { return completeness; }
}
