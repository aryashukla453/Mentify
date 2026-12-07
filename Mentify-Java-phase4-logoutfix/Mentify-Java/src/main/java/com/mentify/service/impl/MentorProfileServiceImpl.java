package com.mentify.service.impl;

import com.mentify.dto.MentorProfileForm;
import com.mentify.dto.MentorProfileView;
import com.mentify.entity.MentorProfile;
import com.mentify.entity.User;
import com.mentify.entity.enums.RoleName;
import com.mentify.exception.ConflictException;
import com.mentify.exception.ForbiddenOperationException;
import com.mentify.exception.ResourceNotFoundException;
import com.mentify.mapper.ProfileMapper;
import com.mentify.repository.MentorProfileRepository;
import com.mentify.repository.UserRepository;
import com.mentify.service.MentorProfileService;
import com.mentify.service.ReferenceDataService;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MentorProfileServiceImpl implements MentorProfileService {

    private final MentorProfileRepository mentorProfileRepository;
    private final UserRepository userRepository;
    private final ReferenceDataService referenceData;
    private final ProfileMapper mapper;

    public MentorProfileServiceImpl(MentorProfileRepository mentorProfileRepository, UserRepository userRepository,
                                    ReferenceDataService referenceData, ProfileMapper mapper) {
        this.mentorProfileRepository = mentorProfileRepository;
        this.userRepository = userRepository;
        this.referenceData = referenceData;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MentorProfileView> findOwn(Long userId) {
        return mentorProfileRepository.findByUserId(userId).map(mapper::toMentorView);
    }

    @Override
    @Transactional(readOnly = true)
    public MentorProfileForm formFor(Long userId) {
        return mentorProfileRepository.findByUserId(userId).map(mapper::toMentorForm).orElseGet(MentorProfileForm::new);
    }

    @Override
    @Transactional
    public MentorProfileView saveOwn(Long userId, MentorProfileForm form) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User", userId));
        if (user.getRole().getName() != RoleName.ROLE_MENTOR) {
            throw new ForbiddenOperationException("Only mentors can have a mentor profile");
        }
        // Ownership: the profile is always looked up by the authenticated user's id, never by an id from the request.
        MentorProfile profile = mentorProfileRepository.findByUserId(userId)
                .orElseGet(() -> new MentorProfile(user, form.getJobTitle().trim(), form.getCompany().trim(),
                        form.getYearsExperience()));
        profile.setJobTitle(form.getJobTitle().trim());
        profile.setCompany(form.getCompany().trim());
        profile.setBio(blankToNull(form.getBio()));
        profile.setQualification(blankToNull(form.getQualification()));
        profile.setYearsExperience(form.getYearsExperience());
        profile.setDepartment(referenceData.resolveDepartment(form.getDepartmentId()));
        profile.setCategory(referenceData.resolveCategory(form.getCategoryId()));
        profile.setSkills(referenceData.resolveSkills(form.getSkillIds()));
        profile.setPreferredCommunication(form.getPreferredCommunication());
        profile.setAcceptingRequests(form.isAcceptingRequests());
        try {
            MentorProfile saved = mentorProfileRepository.saveAndFlush(profile);
            return mapper.toMentorView(saved);
        } catch (DataIntegrityViolationException ex) {
            // two simultaneous first saves: the unique(user_id) constraint decides
            throw new ConflictException("Your profile was just created in another window. Reload and try again.");
        }
    }

    static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
