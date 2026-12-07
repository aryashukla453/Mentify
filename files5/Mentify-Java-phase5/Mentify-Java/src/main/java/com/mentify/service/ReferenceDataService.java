package com.mentify.service;

import com.mentify.entity.Category;
import com.mentify.entity.Department;
import com.mentify.entity.Skill;
import java.util.List;
import java.util.Set;

/** Reference lists for form drop-downs, and validated look-ups of ids submitted by forms. */
public interface ReferenceDataService {

    List<Department> departments();

    List<Category> categories();

    List<Skill> skills();

    /** Resolves ids to skills; throws BadRequestException if any id is unknown. null/empty gives an empty set. */
    Set<Skill> resolveSkills(List<Long> ids);

    /** null id gives null; unknown id throws BadRequestException. */
    Department resolveDepartment(Long id);

    /** null id gives null; unknown id throws BadRequestException. */
    Category resolveCategory(Long id);
}
