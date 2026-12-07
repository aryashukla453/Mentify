package com.mentify.service;

import com.mentify.dto.LoginRequest;
import com.mentify.dto.RegisterRequest;
import com.mentify.security.AuthenticatedUser;

public interface AuthService {

    /** Result of a successful login: the user and a freshly signed JWT. */
    record LoginResult(AuthenticatedUser user, String token) {
    }

    /** Creates a MENTEE or MENTOR account. Throws ConflictException if the e-mail exists. */
    AuthenticatedUser register(RegisterRequest request);

    /** Verifies credentials. Throws UnauthorizedException (bad credentials) or ForbiddenOperationException (disabled). */
    LoginResult login(LoginRequest request);
}
