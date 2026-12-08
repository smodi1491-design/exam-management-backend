package com.exam.security;

import java.util.Collections;
import java.util.Optional;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.exam.repository.UserRepository;

/**
 * Loads admin and database user principals with their Spring Security role authority.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        if ("admin".equalsIgnoreCase(username)) {
            return new User(
                    "admin",
                    "$2a$10$DowJonesIndexiK0v9QmL8nOe5Jb9rK6wT4vM5N6Q7P8R9S0T1U2V3",
                    Collections.singleton(new SimpleGrantedAuthority("ROLE_ADMIN"))
            );
        }

        Optional<com.exam.entity.User> dbUser = userRepository.findByEmail(username.trim().toLowerCase());
        if (dbUser.isPresent()) {
            com.exam.entity.User u = dbUser.get();
            String role = (u.getRole() != null && !u.getRole().isBlank()) ? u.getRole().trim() : "ROLE_CANDIDATE";
            return new User(
                    u.getEmail(),
                    u.getPassword(),
                    Collections.singleton(new SimpleGrantedAuthority(role))
            );
        }

        throw new UsernameNotFoundException("User Not Found: " + username);
    }
}
