package com.mentify.service.impl;

import com.mentify.dto.MentorProfileView;
import com.mentify.dto.MentorSearchCriteria;
import com.mentify.dto.PageResult;
import com.mentify.entity.MentorProfile;
import com.mentify.exception.ResourceNotFoundException;
import com.mentify.mapper.ProfileMapper;
import com.mentify.repository.MentorProfileRepository;
import com.mentify.repository.MentorSpecifications;
import com.mentify.service.MentorDiscoveryService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class MentorDiscoveryServiceImpl implements MentorDiscoveryService {

    private final MentorProfileRepository mentorProfileRepository;
    private final ProfileMapper mapper;

    public MentorDiscoveryServiceImpl(MentorProfileRepository mentorProfileRepository, ProfileMapper mapper) {
        this.mentorProfileRepository = mentorProfileRepository;
        this.mapper = mapper;
    }

    @Override
    public PageResult<MentorProfileView> search(MentorSearchCriteria criteria) {
        PageRequest pageable = PageRequest.of(Math.max(0, criteria.getPage()), MentorSearchCriteria.PAGE_SIZE,
                sortFor(criteria.getSort()));
        Page<MentorProfile> page = mentorProfileRepository.findAll(MentorSpecifications.matching(criteria), pageable);
        return new PageResult<>(page.getContent().stream().map(mapper::toMentorView).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    @Override
    public MentorProfileView getMentor(Long profileId) {
        MentorProfile profile = mentorProfileRepository.findById(profileId)
                .filter(p -> p.getUser().isEnabled())
                .orElseThrow(() -> new ResourceNotFoundException("Mentor", profileId));
        return mapper.toMentorView(profile);
    }

    /** Unknown sort values fall back to experience; "id" is always the last tie-breaker so paging is stable. */
    static Sort sortFor(String sort) {
        String key = sort == null ? "" : sort.toLowerCase();
        Sort primary = switch (key) {
            case "rating" -> Sort.by(Sort.Order.desc("avgRating"), Sort.Order.desc("yearsExperience"));
            case "name" -> Sort.by(Sort.Order.asc("user.fullName"));
            default -> Sort.by(Sort.Order.desc("yearsExperience"), Sort.Order.desc("avgRating"));
        };
        return primary.and(Sort.by(Sort.Order.asc("id")));
    }
}
