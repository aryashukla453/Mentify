package com.mentify.dto;

import com.mentify.entity.enums.CommunicationMode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

/** Input for creating/updating the logged-in mentor's own profile. It deliberately has no id or user field. */
public class MentorProfileForm {

    @NotBlank(message = "Job title is required")
    @Size(max = 100, message = "Job title must be at most 100 characters")
    private String jobTitle;

    @NotBlank(message = "Company / organisation is required")
    @Size(max = 100, message = "Company must be at most 100 characters")
    private String company;

    @Size(max = 2000, message = "Biography must be at most 2000 characters")
    private String bio;

    @Size(max = 150, message = "Qualification must be at most 150 characters")
    private String qualification;

    @NotNull(message = "Years of experience is required")
    @Min(value = 0, message = "Years of experience cannot be negative")
    @Max(value = 60, message = "Years of experience must be at most 60")
    private Integer yearsExperience;

    private Long departmentId;

    @NotNull(message = "Choose your area of expertise")
    private Long categoryId;

    @NotEmpty(message = "Select at least one skill")
    @Size(max = 15, message = "Select at most 15 skills")
    private List<Long> skillIds = new ArrayList<>();

    @NotNull(message = "Choose a communication preference")
    private CommunicationMode preferredCommunication = CommunicationMode.ANY;

    private boolean acceptingRequests = true;

    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }
    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public String getQualification() { return qualification; }
    public void setQualification(String qualification) { this.qualification = qualification; }
    public Integer getYearsExperience() { return yearsExperience; }
    public void setYearsExperience(Integer yearsExperience) { this.yearsExperience = yearsExperience; }
    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public List<Long> getSkillIds() { return skillIds; }
    public void setSkillIds(List<Long> skillIds) { this.skillIds = skillIds == null ? new ArrayList<>() : skillIds; }
    public CommunicationMode getPreferredCommunication() { return preferredCommunication; }
    public void setPreferredCommunication(CommunicationMode mode) { this.preferredCommunication = mode; }
    public boolean isAcceptingRequests() { return acceptingRequests; }
    public void setAcceptingRequests(boolean acceptingRequests) { this.acceptingRequests = acceptingRequests; }
}
