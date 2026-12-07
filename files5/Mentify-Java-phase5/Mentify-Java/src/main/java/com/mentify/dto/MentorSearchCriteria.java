package com.mentify.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

/** Filters of the mentor discovery page. All fields are optional. Bound from query parameters. */
public class MentorSearchCriteria {

    public static final int PAGE_SIZE = 9;

    @Size(max = 100, message = "Search text is too long")
    private String q;

    private Long categoryId;

    /** A mentor matches if he/she has ANY of the selected skills. */
    private List<Long> skillIds = new ArrayList<>();

    @Min(value = 0, message = "Minimum years cannot be negative")
    @Max(value = 60, message = "Minimum years must be at most 60")
    private Integer minYears;

    /** "available" (default) = only mentors accepting new mentees, "all" = everyone. */
    private String availability = "available";

    /** experience | rating | name */
    private String sort = "experience";

    @Min(0)
    private int page = 0;

    public String getQ() { return q; }
    public void setQ(String q) { this.q = q; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public List<Long> getSkillIds() { return skillIds; }
    public void setSkillIds(List<Long> skillIds) { this.skillIds = skillIds == null ? new ArrayList<>() : skillIds; }
    public Integer getMinYears() { return minYears; }
    public void setMinYears(Integer minYears) { this.minYears = minYears; }
    public String getAvailability() { return availability; }
    public void setAvailability(String availability) { this.availability = availability; }
    public String getSort() { return sort; }
    public void setSort(String sort) { this.sort = sort; }
    public int getPage() { return page; }
    public void setPage(int page) { this.page = page; }

    public boolean isOnlyAvailable() {
        return !"all".equalsIgnoreCase(availability);
    }
}
