package com.mentify.security;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;

/**
 * One security chain for JSP pages and REST: stateless, JWT in an HttpOnly cookie, CSRF protection
 * for state-changing requests, role-based URL rules.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtService jwtService,
                                                   CustomUserDetailsService userDetailsService,
                                                   AuthCookieManager cookieManager,
                                                   RestAwareEntryPoint entryPoint,
                                                   RestAwareAccessDeniedHandler accessDeniedHandler) throws Exception {
        http
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(f -> f.disable())
                .httpBasic(b -> b.disable())
                .logout(l -> l.disable())
                .requestCache(rc -> rc.disable())
                // CSRF token lives in a cookie (no session). JSP forms post it as the hidden field "_csrf".
                // Pre-login and logout REST calls cannot carry a token, so only those are exempt
                // (they must also be permitted in authorizeHttpRequests below, CSRF and authorization are separate checks).
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .ignoringRequestMatchers("/api/auth/login", "/api/auth/register", "/api/auth/logout"))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(auth -> auth
                        // JSP forwards and the /error dispatch must not be blocked
                        .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                        .requestMatchers("/", "/home", "/login", "/register", "/error",
                                "/css/**", "/js/**", "/images/**", "/favicon.ico").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/api/auth/login", "/api/auth/register").permitAll()
                        // Logout must also work for a caller whose token is missing, expired or invalid
                        // (otherwise the stale cookie could never be cleared). It only clears a cookie, so it is
                        // safe to leave open, and only for POST. The page logout (/logout) is still CSRF-protected.
                        .requestMatchers(HttpMethod.POST, "/api/auth/logout", "/logout").permitAll()
                        .requestMatchers("/admin/**", "/api/admin/**").hasAuthority("ROLE_ADMIN")
                        .requestMatchers("/mentor/**", "/api/mentor/**").hasAuthority("ROLE_MENTOR")
                        .requestMatchers("/mentee/**", "/api/mentee/**").hasAuthority("ROLE_MENTEE")
                        .anyRequest().authenticated())
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, userDetailsService, cookieManager),
                        BasicAuthenticationFilter.class)
                .addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class);
        return http.build();
    }
}
