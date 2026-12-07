package com.mentify.service.impl;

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
import com.mentify.service.AuthService;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private static final String INVALID_CREDENTIALS = "Invalid email or password";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    /** Used to spend the same time on unknown e-mails, so response time does not reveal which e-mails exist. */
    private final String dummyHash;

    public AuthServiceImpl(UserRepository userRepository, RoleRepository roleRepository,
                           PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.dummyHash = passwordEncoder.encode("not-a-real-password-0");
    }

    @Override
    @Transactional
    public AuthenticatedUser register(RegisterRequest request) {
        RoleName roleName = toRegistrableRole(request.role());
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadRequestException("Password must be at most 72 bytes long");
        }
        String email = normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException("Role " + roleName + " is not seeded"));
        User user = new User(email, passwordEncoder.encode(request.password()),
                request.fullName().trim(), role);
        try {
            return AuthenticatedUser.from(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException ex) {
            // two simultaneous registrations with the same e-mail: the unique index decides
            throw new ConflictException("An account with this email already exists");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public LoginResult login(LoginRequest request) {
        User user = userRepository.findByEmail(normalize(request.email())).orElse(null);
        String hash = user == null ? dummyHash : user.getPasswordHash();
        boolean matches = passwordEncoder.matches(request.password(), hash);
        if (user == null || !matches) {
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }
        if (!user.isEnabled()) {
            // only revealed after the correct password was given
            throw new ForbiddenOperationException("This account has been disabled");
        }
        AuthenticatedUser principal = AuthenticatedUser.from(user);
        return new LoginResult(principal, jwtService.generateToken(principal));
    }

    /** Whitelist: only MENTEE and MENTOR can be self-registered. Anything else, including ADMIN, is refused. */
    private static RoleName toRegistrableRole(String requested) {
        String value = requested == null ? "" : requested.trim().toUpperCase(Locale.ROOT);
        return switch (value) {
            case "MENTEE" -> RoleName.ROLE_MENTEE;
            case "MENTOR" -> RoleName.ROLE_MENTOR;
            default -> throw new BadRequestException("Role must be MENTEE or MENTOR");
        };
    }

    private static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
