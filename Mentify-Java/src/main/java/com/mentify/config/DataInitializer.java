package com.mentify.config;

import com.mentify.entity.Category;
import com.mentify.entity.Department;
import com.mentify.entity.Role;
import com.mentify.entity.Skill;
import com.mentify.entity.enums.RoleName;
import com.mentify.repository.CategoryRepository;
import com.mentify.repository.DepartmentRepository;
import com.mentify.repository.RoleRepository;
import com.mentify.repository.SkillRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds reference data the application cannot work without: the three roles, plus starter
 * departments, specializations and skills. It is idempotent: existing rows are never duplicated.
 * No user accounts and no credentials are created here.
 */
@Component
@Order(2)
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private static final List<String> DEPARTMENTS = List.of(
            "Computer Science and Engineering",
            "Information Technology",
            "Electronics and Communication Engineering",
            "Electrical Engineering",
            "Mechanical Engineering",
            "Civil Engineering",
            "Management Studies");

    private static final List<String> CATEGORIES = List.of(
            "Software Development",
            "Data Science and AI",
            "Cloud and DevOps",
            "Cyber Security",
            "Core Engineering",
            "Research and Higher Studies",
            "Entrepreneurship",
            "Career and Placement Guidance");

    private static final List<String> SKILLS = List.of(
            "Java", "Spring Boot", "Python", "JavaScript", "React", "SQL", "MySQL",
            "Data Structures and Algorithms", "System Design", "Docker", "Kubernetes", "AWS",
            "Git", "Machine Learning", "Data Analysis", "Cyber Security", "Networking",
            "Operating Systems", "Database Management", "Web Development", "Android Development",
            "Interview Preparation", "Resume Building", "Research Methods", "Communication Skills");

    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final CategoryRepository categoryRepository;
    private final SkillRepository skillRepository;

    public DataInitializer(RoleRepository roleRepository,
                           DepartmentRepository departmentRepository,
                           CategoryRepository categoryRepository,
                           SkillRepository skillRepository) {
        this.roleRepository = roleRepository;
        this.departmentRepository = departmentRepository;
        this.categoryRepository = categoryRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        for (RoleName name : RoleName.values()) {
            if (roleRepository.findByName(name).isEmpty()) {
                roleRepository.save(new Role(name));
            }
        }
        DEPARTMENTS.stream()
                .filter(n -> !departmentRepository.existsByName(n))
                .forEach(n -> departmentRepository.save(new Department(n)));
        CATEGORIES.stream()
                .filter(n -> !categoryRepository.existsByName(n))
                .forEach(n -> categoryRepository.save(new Category(n)));
        SKILLS.stream()
                .filter(n -> !skillRepository.existsByNameIgnoreCase(n))
                .forEach(n -> skillRepository.save(new Skill(n)));
        log.info("Reference data ready: {} roles, {} departments, {} categories, {} skills",
                roleRepository.count(), departmentRepository.count(),
                categoryRepository.count(), skillRepository.count());
    }
}
