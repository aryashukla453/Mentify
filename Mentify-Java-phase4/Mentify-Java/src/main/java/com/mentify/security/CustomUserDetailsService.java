package com.mentify.security;

import com.mentify.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Loads a user by e-mail for the JWT filter. Reads the database on every call so a disabled account is blocked at once. */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return userRepository.findByEmail(email == null ? "" : email.trim().toLowerCase())
                .map(AuthenticatedUser::from)
                .orElseThrow(() -> new UsernameNotFoundException("No user with this e-mail"));
    }
}
