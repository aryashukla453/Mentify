package com.mentify.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Reads the JWT from the cookie. If it is valid and the user still exists and is enabled,
 * the user is placed in the SecurityContext for this request only (no HTTP session).
 * An invalid, tampered or expired token simply leaves the request anonymous.
 * Not a Spring bean on purpose: SecurityConfig adds it to the security chain only.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final AuthCookieManager cookieManager;

    public JwtAuthenticationFilter(JwtService jwtService, CustomUserDetailsService userDetailsService,
                                   AuthCookieManager cookieManager) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.cookieManager = cookieManager;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String token = cookieManager.read(request);
        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            jwtService.validateAndGetEmail(token).ifPresent(email -> authenticate(request, email));
        }
        chain.doFilter(request, response);
    }

    private void authenticate(HttpServletRequest request, String email) {
        try {
            UserDetails user = userDetailsService.loadUserByUsername(email);
            if (!user.isEnabled()) {
                return;
            }
            var authentication = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (UsernameNotFoundException ignored) {
            // user was deleted after the token was issued: stay anonymous
        }
    }
}
