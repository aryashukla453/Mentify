package com.mentify.service.impl;

import com.mentify.dto.MentorProfileView;
import com.mentify.dto.RecommendationResult;
import com.mentify.dto.RecommendationView;
import com.mentify.entity.MenteeProfile;
import com.mentify.entity.MentorProfile;
import com.mentify.entity.Skill;
import com.mentify.mapper.ProfileMapper;
import com.mentify.matching.CriterionScore;
import com.mentify.matching.MatchResult;
import com.mentify.matching.MatchingEngine;
import com.mentify.matching.MenteeInput;
import com.mentify.matching.MentorInput;
import com.mentify.repository.MenteeProfileRepository;
import com.mentify.repository.MentorProfileRepository;
import com.mentify.service.RecommendationService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Loads real profile data, converts it to engine inputs, runs the rule-based engine and builds the explained result. */
@Service
@Transactional(readOnly = true)
public class RecommendationServiceImpl implements RecommendationService {

    private final MenteeProfileRepository menteeProfileRepository;
    private final MentorProfileRepository mentorProfileRepository;
    private final MatchingEngine engine;
    private final ProfileMapper mapper;

    public RecommendationServiceImpl(MenteeProfileRepository menteeProfileRepository,
                                     MentorProfileRepository mentorProfileRepository,
                                     MatchingEngine engine, ProfileMapper mapper) {
        this.menteeProfileRepository = menteeProfileRepository;
        this.mentorProfileRepository = mentorProfileRepository;
        this.engine = engine;
        this.mapper = mapper;
    }

    @Override
    public RecommendationResult recommendFor(Long menteeUserId, int limit) {
        Optional<MenteeProfile> found = menteeProfileRepository.findByUserId(menteeUserId);
        if (found.isEmpty()) {
            return new RecommendationResult(false, false, List.of(), List.of());
        }
        MenteeProfile mentee = found.get();
        MenteeInput input = new MenteeInput(
                names(mentee.getSkills()), names(mentee.getInterests()),
                mentee.getTargetCategory() == null ? null : mentee.getTargetCategory().getId(),
                mentee.getDepartment() == null ? null : mentee.getDepartment().getId(),
                mentee.getEducationLevel());
        if (!input.hasMatchingInputs()) {
            return new RecommendationResult(true, false, List.of(), List.of());
        }

        List<MentorProfile> candidates = mentorProfileRepository.findByAcceptingRequestsTrueAndUserEnabledTrue();
        Map<Long, MentorProfile> byId = new HashMap<>();
        List<MentorInput> mentorInputs = new ArrayList<>();
        for (MentorProfile m : candidates) {
            byId.put(m.getId(), m);
            mentorInputs.add(new MentorInput(m.getId(), names(m.getSkills()),
                    m.getCategory() == null ? null : m.getCategory().getId(),
                    m.getCategory() == null ? null : m.getCategory().getName(),
                    m.getDepartment() == null ? null : m.getDepartment().getId(),
                    m.getDepartment() == null ? null : m.getDepartment().getName(),
                    m.getYearsExperience()));
        }

        List<MatchResult> ranked = engine.rank(input, mentorInputs);
        List<RecommendationView> items = new ArrayList<>();
        for (MatchResult r : ranked.stream().limit(Math.max(0, limit)).toList()) {
            MentorProfileView view = mapper.toMentorView(byId.get(r.mentorProfileId()));
            items.add(new RecommendationView(view, r.percentage(), breakdown(r), r.reasons()));
        }
        List<String> notScored = ranked.isEmpty() ? List.of() : ranked.get(0).notScored();
        return new RecommendationResult(true, true, items, notScored);
    }

    private static List<String> breakdown(MatchResult r) {
        List<String> lines = new ArrayList<>();
        for (CriterionScore c : r.criteria()) {
            lines.add(String.format(Locale.ROOT, "%s: %.1f / %.1f", c.label(), c.points(), c.maxPoints()));
        }
        return lines;
    }

    private static Set<String> names(Set<Skill> skills) {
        Set<String> names = new HashSet<>();
        skills.forEach(s -> names.add(s.getName()));
        return names;
    }
}
