package com.mentify.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mentify.entity.Role;
import com.mentify.entity.User;
import com.mentify.entity.enums.RoleName;
import com.mentify.repository.RoleRepository;
import com.mentify.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AdminSeederTest {

    private final UserRepository users = mock(UserRepository.class);
    private final RoleRepository roles = mock(RoleRepository.class);
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

    private AdminSeeder seeder(String email, String password) {
        MentifyProperties props = new MentifyProperties("Asia/Kolkata", new MentifyProperties.Jitsi("meet.jit.si", 10, 15),
                new MentifyProperties.Jwt("x".repeat(40), 60, "mentify_token", false),
                new MentifyProperties.Admin(email, password),
                new MentifyProperties.Matching(35, 30, 20, 15));
        when(roles.findByName(RoleName.ROLE_ADMIN)).thenReturn(Optional.of(new Role(RoleName.ROLE_ADMIN)));
        return new AdminSeeder(props, users, roles, encoder);
    }

    @Test
    void createsAdminWithHashedPasswordWhenBothValuesAreSet() {
        seeder(" Admin@Example.com ", "AdminPass1").run();
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("admin@example.com");
        assertThat(saved.getValue().getRole().getName()).isEqualTo(RoleName.ROLE_ADMIN);
        assertThat(saved.getValue().getPasswordHash()).startsWith("$2").isNotEqualTo("AdminPass1");
    }

    @Test
    void doesNothingWhenEmailOrPasswordIsMissing() {
        seeder("", "AdminPass1").run();
        seeder("admin@example.com", "").run();
        seeder(null, null).run();
        verify(users, never()).save(any());
    }

    @Test
    void doesNotTouchAnExistingAccount() {
        when(users.existsByEmail("admin@example.com")).thenReturn(true);
        seeder("admin@example.com", "AdminPass1").run();
        verify(users, never()).save(any());
    }

    @Test
    void rejectsTooShortPassword() {
        seeder("admin@example.com", "short").run();
        verify(users, never()).save(any());
    }
}
