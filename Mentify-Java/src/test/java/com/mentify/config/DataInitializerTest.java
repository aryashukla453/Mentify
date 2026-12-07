package com.mentify.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.mentify.entity.enums.RoleName;
import com.mentify.repository.CategoryRepository;
import com.mentify.repository.DepartmentRepository;
import com.mentify.repository.RoleRepository;
import com.mentify.repository.SkillRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class DataInitializerTest {

    @Autowired private RoleRepository roleRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private SkillRepository skillRepository;
    @Autowired private DataInitializer dataInitializer;

    @Test
    void seedsAllThreeRoles() {
        for (RoleName name : RoleName.values()) {
            assertThat(roleRepository.findByName(name)).isPresent();
        }
        assertThat(roleRepository.count()).isEqualTo(3);
    }

    @Test
    void seedsReferenceData() {
        assertThat(departmentRepository.existsByName("Computer Science and Engineering")).isTrue();
        assertThat(categoryRepository.existsByName("Software Development")).isTrue();
        assertThat(skillRepository.existsByNameIgnoreCase("java")).isTrue();
    }

    @Test
    void runningTwiceDoesNotDuplicateRows() {
        long roles = roleRepository.count();
        long skills = skillRepository.count();
        dataInitializer.run();
        assertThat(roleRepository.count()).isEqualTo(roles);
        assertThat(skillRepository.count()).isEqualTo(skills);
    }
}
