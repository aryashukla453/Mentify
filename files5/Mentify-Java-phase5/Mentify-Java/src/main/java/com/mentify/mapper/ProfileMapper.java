package com.mentify.mapper;

import com.mentify.dto.MenteeProfileForm;
import com.mentify.dto.MenteeProfileView;
import com.mentify.dto.MentorProfileForm;
import com.mentify.dto.MentorProfileView;
import com.mentify.entity.MenteeProfile;
import com.mentify.entity.MentorProfile;
import com.mentify.entity.Skill;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Converts profile entities to view/form DTOs. Must be called inside a transaction because
 * associations are lazy (open-in-view is off).
 */
@Component
public class ProfileMapper {

    public MentorProfileView toMentorView(MentorProfile p) {
        boolean hasBio = notBlank(p.getBio());
        boolean hasQualification = notBlank(p.getQualification());
        int filled = 2 // job title and company are mandatory
                + (hasBio ? 1 : 0) + (hasQualification ? 1 : 0)
                + (p.getDepartment() != null ? 1 : 0) + (p.getCategory() != null ? 1 : 0)
                + (!p.getSkills().isEmpty() ? 1 : 0) + (p.getYearsExperience() > 0 ? 1 : 0);
        return new MentorProfileView(
                p.getId(), p.getUser().getFullName(), p.getJobTitle(), p.getCompany(), p.getBio(),
                p.getQualification(), p.getYearsExperience(),
                p.getDepartment() == null ? null : p.getDepartment().getId(),
                p.getDepartment() == null ? null : p.getDepartment().getName(),
                p.getCategory() == null ? null : p.getCategory().getId(),
                p.getCategory() == null ? null : p.getCategory().getName(),
                skillNames(p.getSkills()), p.getAvgRating(), p.getReviewCount(),
                p.getPreferredCommunication().name(), p.isAcceptingRequests(),
                Math.round(100f * filled / 8));
    }

    public MenteeProfileView toMenteeView(MenteeProfile p) {
        int filled = 1 // education level always has a value
                + (notBlank(p.getInstitution()) ? 1 : 0) + (p.getYearOfStudy() != null ? 1 : 0)
                + (p.getDepartment() != null ? 1 : 0) + (notBlank(p.getCareerGoals()) ? 1 : 0)
                + (notBlank(p.getMentorshipNeeds()) ? 1 : 0) + (p.getTargetCategory() != null ? 1 : 0)
                + (!p.getSkills().isEmpty() ? 1 : 0) + (!p.getInterests().isEmpty() ? 1 : 0);
        return new MenteeProfileView(
                p.getId(), p.getUser().getFullName(), p.getEducationLevel().name(), p.getInstitution(),
                p.getYearOfStudy(), p.getDepartment() == null ? null : p.getDepartment().getName(),
                p.getCareerGoals(), p.getMentorshipNeeds(),
                p.getTargetCategory() == null ? null : p.getTargetCategory().getName(),
                skillNames(p.getSkills()), skillNames(p.getInterests()),
                p.getPreferredCommunication().name(), Math.round(100f * filled / 9));
    }

    public MentorProfileForm toMentorForm(MentorProfile p) {
        MentorProfileForm f = new MentorProfileForm();
        f.setJobTitle(p.getJobTitle());
        f.setCompany(p.getCompany());
        f.setBio(p.getBio());
        f.setQualification(p.getQualification());
        f.setYearsExperience(p.getYearsExperience());
        f.setDepartmentId(p.getDepartment() == null ? null : p.getDepartment().getId());
        f.setCategoryId(p.getCategory() == null ? null : p.getCategory().getId());
        f.setSkillIds(ids(p.getSkills()));
        f.setPreferredCommunication(p.getPreferredCommunication());
        f.setAcceptingRequests(p.isAcceptingRequests());
        return f;
    }

    public MenteeProfileForm toMenteeForm(MenteeProfile p) {
        MenteeProfileForm f = new MenteeProfileForm();
        f.setEducationLevel(p.getEducationLevel());
        f.setInstitution(p.getInstitution());
        f.setYearOfStudy(p.getYearOfStudy());
        f.setDepartmentId(p.getDepartment() == null ? null : p.getDepartment().getId());
        f.setCareerGoals(p.getCareerGoals());
        f.setMentorshipNeeds(p.getMentorshipNeeds());
        f.setTargetCategoryId(p.getTargetCategory() == null ? null : p.getTargetCategory().getId());
        f.setSkillIds(ids(p.getSkills()));
        f.setInterestIds(ids(p.getInterests()));
        f.setPreferredCommunication(p.getPreferredCommunication());
        return f;
    }

    private static List<String> skillNames(Collection<Skill> skills) {
        return skills.stream().map(Skill::getName).sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    private static List<Long> ids(Collection<Skill> skills) {
        List<Long> ids = new ArrayList<>(skills.stream().map(Skill::getId).sorted(Comparator.naturalOrder()).toList());
        return ids;
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
