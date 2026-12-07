package com.mentify.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mentify.dto.LoginRequest;
import com.mentify.dto.RegisterRequest;
import com.mentify.entity.Role;
import com.mentify.entity.User;
import com.mentify.entity.enums.RoleName;
import com.mentify.exception.BadRequestException;
import com.mentify.exception.ConflictException;
import com.mentify.exception.ForbiddenOperationException;
import com.mentify.exception.UnauthorizedException;
import com.mentify.repository.RoleRepository;
import com.mentify.repository.UserRepository;
import com.mentify.security.AuthenticatedUser;
import com.mentify.security.JwtService;
import com.mentify.service.impl.AuthServiceImpl;
import java.time.Clock;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Unit test of AuthServiceImpl with mocked repositories and a real BCrypt encoder. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4); // low cost keeps the test fast
    private AuthServiceImpl service;

    @BeforeEach
    void setUp() {
        JwtService jwt = new JwtService("unit-test-secret-0123456789-0123456789-abcdef", 60, Clock.systemUTC());
        service = new AuthServiceImpl(userRepository, roleRepository, encoder, jwt);
        when(roleRepository.findByName(RoleName.ROLE_MENTEE)).thenReturn(Optional.of(new Role(RoleName.ROLE_MENTEE)));
        when(roleRepository.findByName(RoleName.ROLE_MENTOR)).thenReturn(Optional.of(new Role(RoleName.ROLE_MENTOR)));
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static RegisterRequest request(String role) {
        return new RegisterRequest("  Arya Shukla ", "  Arya@Example.COM ", "Secret123", role);
    }

    @Test
    void registrationStoresBcryptHashNeverThePlainPassword() {
        service.register(request("MENTEE"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(saved.capture());
        User user = saved.getValue();
        assertThat(user.getPasswordHash()).isNotEqualTo("Secret123").startsWith("$2");
        assertThat(encoder.matches("Secret123", user.getPasswordHash())).isTrue();
    }

    @Test
    void registrationNormalisesEmailAndName() {
        service.register(request("mentor"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("arya@example.com");
        assertThat(saved.getValue().getFullName()).isEqualTo("Arya Shukla");
        assertThat(saved.getValue().getRole().getName()).isEqualTo(RoleName.ROLE_MENTOR);
    }

    @Test
    void duplicateEmailIsRejected() {
        when(userRepository.existsByEmail("arya@example.com")).thenReturn(true);
        assertThatThrownBy(() -> service.register(request("MENTEE"))).isInstanceOf(ConflictException.class);
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void adminAndUnknownRolesCannotBeRegistered() {
        for (String role : new String[] {"ADMIN", "ROLE_ADMIN", "admin", "", null, "SUPERUSER"}) {
            assertThatThrownBy(() -> service.register(request(role))).isInstanceOf(BadRequestException.class);
        }
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void passwordLongerThan72BytesIsRejected() {
        RegisterRequest longPassword = new RegisterRequest("Arya", "a@b.com", "a1" + "x".repeat(80), "MENTEE");
        assertThatThrownBy(() -> service.register(longPassword)).isInstanceOf(BadRequestException.class);
    }

    private User storedUser(boolean enabled) {
        User user = new User("arya@example.com", encoder.encode("Secret123"), "Arya",
                new Role(RoleName.ROLE_MENTEE));
        user.setEnabled(enabled);
        when(userRepository.findByEmail("arya@example.com")).thenReturn(Optional.of(user));
        return user;
    }

    @Test
    void loginWithCorrectPasswordReturnsUserAndToken() {
        storedUser(true);
        AuthService.LoginResult result = service.login(new LoginRequest("ARYA@example.com", "Secret123"));
        assertThat(result.token()).isNotBlank();
        AuthenticatedUser principal = result.user();
        assertThat(principal.getUsername()).isEqualTo("arya@example.com");
        assertThat(principal.getRole()).isEqualTo(RoleName.ROLE_MENTEE);
    }

    @Test
    void loginWithWrongPasswordOrUnknownEmailGivesTheSameError() {
        storedUser(true);
        assertThatThrownBy(() -> service.login(new LoginRequest("arya@example.com", "Wrong123")))
                .isInstanceOf(UnauthorizedException.class).hasMessage("Invalid email or password");
        assertThatThrownBy(() -> service.login(new LoginRequest("nobody@example.com", "Secret123")))
                .isInstanceOf(UnauthorizedException.class).hasMessage("Invalid email or password");
    }

    @Test
    void disabledUserCannotLogIn() {
        storedUser(false);
        assertThatThrownBy(() -> service.login(new LoginRequest("arya@example.com", "Secret123")))
                .isInstanceOf(ForbiddenOperationException.class);
    }
}
