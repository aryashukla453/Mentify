package com.mentify.service.impl;

import com.mentify.dto.MenteeProfileForm;
import com.mentify.dto.MenteeProfileView;
import com.mentify.entity.MenteeProfile;
import com.mentify.entity.User;
import com.mentify.entity.enums.RoleName;
import com.mentify.exception.ConflictException;
import com.mentify.exception.ForbiddenOperationException;
import com.mentify.exception.ResourceNotFoundException;
import com.mentify.mapper.ProfileMapper;
import com.mentify.repository.MenteeProfileRepository;
import com.mentify.repository.UserRepository;
import com.mentify.service.MenteeProfileService;
import com.mentify.service.ReferenceDataService;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MenteeProfileServiceImpl implements MenteeProfileService {

    private final MenteeProfileRepository menteeProfileRepository;
    private final UserRepository userRepository;
    private final ReferenceDataService referenceData;
    private final ProfileMapper mapper;

    public MenteeProfileServiceImpl(MenteeProfileRepository menteeProfileRepository, UserRepository userRepository,
                                    ReferenceDataService referenceData, ProfileMapper mapper) {
        this.menteeProfileRepository = menteeProfileRepository;
        this.userRepository = userRepository;
        this.referenceData = referenceData;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MenteeProfileView> findOwn(Long userId) {
        return menteeProfileRepository.findByUserId(userId).map(mapper::toMenteeView);
    }

    @Override
    @Transactional(readOnly = true)
    public MenteeProfileForm formFor(Long userId) {
        return menteeProfileRepository.findByUserId(userId).map(mapper::toMenteeForm).orElseGet(MenteeProfileForm::new);
    }

    @Override
    @Transactional
    public MenteeProfileView saveOwn(Long userId, MenteeProfileForm form) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User", userId));
        if (user.getRole().getName() != RoleName.ROLE_MENTEE) {
            throw new ForbiddenOperationException("Only mentees can have a mentee profile");
        }
        MenteeProfile profile = menteeProfileRepository.findByUserId(userId)
                .orElseGet(() -> new MenteeProfile(user));
        profile.setEducationLevel(form.getEducationLevel());
        profile.setInstitution(MentorProfileServiceImpl.blankToNull(form.getInstitution()));
        profile.setYearOfStudy(form.getYearOfStudy());
        profile.setDepartment(referenceData.resolveDepartment(form.getDepartmentId()));
        profile.setCareerGoals(MentorProfileServiceImpl.blankToNull(form.getCareerGoals()));
        profile.setMentorshipNeeds(MentorProfileServiceImpl.blankToNull(form.getMentorshipNeeds()));
        profile.setTargetCategory(referenceData.resolveCategory(form.getTargetCategoryId()));
        profile.setSkills(referenceData.resolveSkills(form.getSkillIds()));
        profile.setInterests(referenceData.resolveSkills(form.getInterestIds()));
        profile.setPreferredCommunication(form.getPreferredCommunication());
        try {
            return mapper.toMenteeView(menteeProfileRepository.saveAndFlush(profile));
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Your profile was just created in another window. Reload and try again.");
        }
    }
}
