package com.mentify.repository;

import com.mentify.dto.MentorSearchCriteria;
import com.mentify.entity.MentorProfile;
import com.mentify.entity.Skill;
import com.mentify.entity.User;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/** Builds the dynamic WHERE clause of the mentor discovery page from the optional filters. */
public final class MentorSpecifications {

    private static final char ESCAPE = '!';

    private MentorSpecifications() {
    }

    public static Specification<MentorProfile> matching(MentorSearchCriteria c) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // only active accounts are discoverable
            Join<MentorProfile, User> user = root.join("user");
            predicates.add(cb.isTrue(user.get("enabled")));

            if (c.getQ() != null && !c.getQ().isBlank()) {
                String pattern = "%" + escapeLike(c.getQ().trim().toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.like(cb.lower(user.get("fullName")), pattern, ESCAPE));
            }
            if (c.getCategoryId() != null) {
                predicates.add(cb.equal(root.get("category").get("id"), c.getCategoryId()));
            }
            if (c.getSkillIds() != null && !c.getSkillIds().isEmpty()) {
                // EXISTS sub-query (instead of JOIN + DISTINCT) keeps paging and sorting correct on MySQL
                Subquery<Long> sub = query.subquery(Long.class);
                Root<MentorProfile> subRoot = sub.from(MentorProfile.class);
                Join<MentorProfile, Skill> skill = subRoot.join("skills");
                sub.select(subRoot.<Long>get("id"))
                        .where(cb.equal(subRoot.get("id"), root.get("id")),
                                skill.get("id").in(c.getSkillIds()));
                predicates.add(cb.exists(sub));
            }
            if (c.getMinYears() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<Integer>get("yearsExperience"), c.getMinYears()));
            }
            if (c.isOnlyAvailable()) {
                predicates.add(cb.isTrue(root.get("acceptingRequests")));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /** Makes %, _ and the escape character itself literal in a LIKE pattern. */
    static String escapeLike(String text) {
        return text.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
