package com.mentify.service.impl;

import com.mentify.entity.Category;
import com.mentify.entity.Department;
import com.mentify.entity.Skill;
import com.mentify.exception.BadRequestException;
import com.mentify.repository.CategoryRepository;
import com.mentify.repository.DepartmentRepository;
import com.mentify.repository.SkillRepository;
import com.mentify.service.ReferenceDataService;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReferenceDataServiceImpl implements ReferenceDataService {

    private static final Sort BY_NAME = Sort.by("name").ascending();

    private final DepartmentRepository departmentRepository;
    private final CategoryRepository categoryRepository;
    private final SkillRepository skillRepository;

    public ReferenceDataServiceImpl(DepartmentRepository departmentRepository,
                                    CategoryRepository categoryRepository,
                                    SkillRepository skillRepository) {
        this.departmentRepository = departmentRepository;
        this.categoryRepository = categoryRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    public List<Department> departments() {
        return departmentRepository.findAll(BY_NAME);
    }

    @Override
    public List<Category> categories() {
        return categoryRepository.findAll(BY_NAME);
    }

    @Override
    public List<Skill> skills() {
        return skillRepository.findAll(BY_NAME);
    }

    @Override
    public Set<Skill> resolveSkills(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashSet<>();
        }
        Set<Long> distinct = new LinkedHashSet<>(ids);
        if (distinct.contains(null)) {
            throw new BadRequestException("Unknown skill selected");
        }
        List<Skill> found = skillRepository.findAllById(distinct);
        if (found.size() != distinct.size()) {
            throw new BadRequestException("Unknown skill selected");
        }
        return new HashSet<>(found);
    }

    @Override
    public Department resolveDepartment(Long id) {
        if (id == null) {
            return null;
        }
        return departmentRepository.findById(id).orElseThrow(() -> new BadRequestException("Unknown department selected"));
    }

    @Override
    public Category resolveCategory(Long id) {
        if (id == null) {
            return null;
        }
        return categoryRepository.findById(id).orElseThrow(() -> new BadRequestException("Unknown field selected"));
    }
}
