package com.mentify.security;

import com.mentify.entity.User;
import com.mentify.entity.enums.RoleName;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Immutable snapshot of the logged-in user, stored in the SecurityContext.
 * It is a plain object (not a JPA entity) so it is safe to use after the transaction has ended.
 */
public class AuthenticatedUser implements UserDetails {

    private final Long id;
    private final String email;
    private final String passwordHash;
    private final String fullName;
    private final RoleName role;
    private final boolean enabled;

    public AuthenticatedUser(Long id, String email, String passwordHash, String fullName,
                             RoleName role, boolean enabled) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.enabled = enabled;
    }

    public static AuthenticatedUser from(User user) {
        return new AuthenticatedUser(user.getId(), user.getEmail(), user.getPasswordHash(),
                user.getFullName(), user.getRole().getName(), user.isEnabled());
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public RoleName getRole() { return role; }

    public boolean isMentee() { return role == RoleName.ROLE_MENTEE; }
    public boolean isMentor() { return role == RoleName.ROLE_MENTOR; }
    public boolean isAdmin() { return role == RoleName.ROLE_ADMIN; }

    /** Dashboard URL of this user's role (used by the redirect after login and by the navbar). */
    public String getDashboardPath() {
        return switch (role) {
            case ROLE_ADMIN -> "/admin/dashboard";
            case ROLE_MENTOR -> "/mentor/dashboard";
            case ROLE_MENTEE -> "/mentee/dashboard";
        };
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role.name()));
    }

    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return email; }
    @Override public boolean isEnabled() { return enabled; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
}
