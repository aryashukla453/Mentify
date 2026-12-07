package com.mentify.support;

import com.mentify.dto.MenteeProfileForm;
import com.mentify.dto.MentorProfileForm;
import com.mentify.entity.User;
import com.mentify.entity.enums.RoleName;
import com.mentify.repository.CategoryRepository;
import com.mentify.repository.DepartmentRepository;
import com.mentify.repository.MenteeProfileRepository;
import com.mentify.repository.MentorProfileRepository;
import com.mentify.repository.RoleRepository;
import com.mentify.repository.SkillRepository;
import com.mentify.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Test helper (only on the test classpath): creates users/forms from the seeded reference data and cleans up. */
@Component
public class TestFixtures {

    public static final String PASSWORD = "Secret123";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final SkillRepository skillRepository;
    private final CategoryRepository categoryRepository;
    private final DepartmentRepository departmentRepository;
    private final MentorProfileRepository mentorProfileRepository;
    private final MenteeProfileRepository menteeProfileRepository;

    public TestFixtures(UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder,
                        SkillRepository skillRepository, CategoryRepository categoryRepository,
                        DepartmentRepository departmentRepository, MentorProfileRepository mentorProfileRepository,
                        MenteeProfileRepository menteeProfileRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.skillRepository = skillRepository;
        this.categoryRepository = categoryRepository;
        this.departmentRepository = departmentRepository;
        this.mentorProfileRepository = mentorProfileRepository;
        this.menteeProfileRepository = menteeProfileRepository;
    }

    public User user(String email, String fullName, RoleName role, boolean enabled) {
        User user = new User(email, passwordEncoder.encode(PASSWORD), fullName,
                roleRepository.findByName(role).orElseThrow());
        user.setEnabled(enabled);
        return userRepository.save(user);
    }

    public User user(String email, RoleName role) {
        return user(email, "Test " + email, role, true);
    }

    public Long skillId(String name) {
        return skillRepository.findByNameIgnoreCase(name).orElseThrow().getId();
    }

    public List<Long> skillIds(String... names) {
        List<Long> ids = new ArrayList<>();
        for (String n : names) {
            ids.add(skillId(n));
        }
        return ids;
    }

    public Long categoryId(String name) {
        return categoryRepository.findByName(name).orElseThrow().getId();
    }

    public Long departmentId(String name) {
        return departmentRepository.findByName(name).orElseThrow().getId();
    }

    public MentorProfileForm mentorForm(String company, int years, String category, boolean accepting, String... skills) {
        MentorProfileForm f = new MentorProfileForm();
        f.setJobTitle("Senior Engineer");
        f.setCompany(company);
        f.setYearsExperience(years);
        f.setCategoryId(categoryId(category));
        f.setSkillIds(skillIds(skills));
        f.setAcceptingRequests(accepting);
        return f;
    }

    public MenteeProfileForm menteeForm(String category, List<String> skills, List<String> interests) {
        MenteeProfileForm f = new MenteeProfileForm();
        f.setCareerGoals("Become a backend developer");
        f.setTargetCategoryId(category == null ? null : categoryId(category));
        f.setSkillIds(skillIds(skills.toArray(new String[0])));
        f.setInterestIds(skillIds(interests.toArray(new String[0])));
        return f;
    }

    /** Profiles first (foreign keys), then users. Every test that creates data must call this in @AfterEach. */
    public void cleanUp() {
        mentorProfileRepository.deleteAll();
        menteeProfileRepository.deleteAll();
        userRepository.deleteAll();
    }

    /** Logs in through the real REST endpoint and returns the authentication cookie. */
    public static Cookie login(MockMvc mockMvc, String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}")).andReturn();
        String header = result.getResponse().getHeaders("Set-Cookie").stream()
                .filter(h -> h.startsWith("mentify_token=")).findFirst()
                .orElseThrow(() -> new IllegalStateException("login failed for " + email));
        int end = header.indexOf(';');
        return new Cookie("mentify_token", header.substring("mentify_token=".length(), end < 0 ? header.length() : end));
    }
}
