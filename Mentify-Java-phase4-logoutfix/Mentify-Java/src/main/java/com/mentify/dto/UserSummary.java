package com.mentify.dto;

import com.mentify.security.AuthenticatedUser;

/** Safe public view of a user (never contains the password hash). */
public record UserSummary(Long id, String fullName, String email, String role) {

    public static UserSummary from(AuthenticatedUser user) {
        return new UserSummary(user.getId(), user.getFullName(), user.getUsername(), user.getRole().name());
    }
}
