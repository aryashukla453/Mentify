package com.mentify.dto;

import com.mentify.entity.enums.CommunicationMode;
import com.mentify.entity.enums.EducationLevel;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

/** Input for creating/updating the logged-in mentee's own profile. It deliberately has no id or user field. */
public class MenteeProfileForm {

    @NotNull(message = "Choose your education level")
    private EducationLevel educationLevel = EducationLevel.UNDERGRADUATE;

    @Size(max = 150, message = "Institution must be at most 150 characters")
    private String institution;

    @Min(value = 1, message = "Year of study must be between 1 and 8")
    @Max(value = 8, message = "Year of study must be between 1 and 8")
    private Integer yearOfStudy;

    private Long departmentId;

    @Size(max = 1000, message = "Career goals must be at most 1000 characters")
    private String careerGoals;

    @Size(max = 1000, message = "Mentorship needs must be at most 1000 characters")
    private String mentorshipNeeds;

    /** Area (career field) in which mentorship is required. */
    private Long targetCategoryId;

    @Size(max = 15, message = "Select at most 15 skills")
    private List<Long> skillIds = new ArrayList<>();

    /** Academic interests / topics the mentee wants to learn. */
    @Size(max = 15, message = "Select at most 15 interests")
    private List<Long> interestIds = new ArrayList<>();

    @NotNull(message = "Choose a communication preference")
    private CommunicationMode preferredCommunication = CommunicationMode.ANY;

    public EducationLevel getEducationLevel() { return educationLevel; }
    public void setEducationLevel(EducationLevel educationLevel) { this.educationLevel = educationLevel; }
    public String getInstitution() { return institution; }
    public void setInstitution(String institution) { this.institution = institution; }
    public Integer getYearOfStudy() { return yearOfStudy; }
    public void setYearOfStudy(Integer yearOfStudy) { this.yearOfStudy = yearOfStudy; }
    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
    public String getCareerGoals() { return careerGoals; }
    public void setCareerGoals(String careerGoals) { this.careerGoals = careerGoals; }
    public String getMentorshipNeeds() { return mentorshipNeeds; }
    public void setMentorshipNeeds(String mentorshipNeeds) { this.mentorshipNeeds = mentorshipNeeds; }
    public Long getTargetCategoryId() { return targetCategoryId; }
    public void setTargetCategoryId(Long targetCategoryId) { this.targetCategoryId = targetCategoryId; }
    public List<Long> getSkillIds() { return skillIds; }
    public void setSkillIds(List<Long> skillIds) { this.skillIds = skillIds == null ? new ArrayList<>() : skillIds; }
    public List<Long> getInterestIds() { return interestIds; }
    public void setInterestIds(List<Long> interestIds) { this.interestIds = interestIds == null ? new ArrayList<>() : interestIds; }
    public CommunicationMode getPreferredCommunication() { return preferredCommunication; }
    public void setPreferredCommunication(CommunicationMode mode) { this.preferredCommunication = mode; }
}
