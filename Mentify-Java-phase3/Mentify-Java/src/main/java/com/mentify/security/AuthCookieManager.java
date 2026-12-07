package com.mentify.security;

import com.mentify.config.MentifyProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/** Writes, clears and reads the authentication cookie: HttpOnly, SameSite=Lax, Secure on HTTPS. */
@Component
public class AuthCookieManager {

    private final MentifyProperties.Jwt jwt;
    private final JwtService jwtService;

    public AuthCookieManager(MentifyProperties properties, JwtService jwtService) {
        this.jwt = properties.jwt();
        this.jwtService = jwtService;
    }

    public String cookieName() {
        return jwt.cookieName();
    }

    public void write(HttpServletRequest request, HttpServletResponse response, String token) {
        add(request, response, token, jwtService.getExpiry());
    }

    public void clear(HttpServletRequest request, HttpServletResponse response) {
        add(request, response, "", Duration.ZERO);
    }

    private void add(HttpServletRequest request, HttpServletResponse response, String value, Duration maxAge) {
        ResponseCookie cookie = ResponseCookie.from(jwt.cookieName(), value)
                .httpOnly(true)
                .secure(request.isSecure() || jwt.cookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAge)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    /** Returns the token from the request cookie, or null. */
    public String read(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie c : cookies) {
            if (jwt.cookieName().equals(c.getName())) {
                return c.getValue();
            }
        }
        return null;
    }
}
