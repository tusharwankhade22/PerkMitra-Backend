package com.perkmitra.security;

import com.perkmitra.entity.User;
import com.perkmitra.repository.UserRepository;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {

        User user = userRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Invalid email or password."));

        if (user.getPasswordHash() == null || user.getPasswordHash().isBlank()) {
            throw new UsernameNotFoundException("Invalid email or password.");
        }

        String role = user.getPlatformRole();

        if (role == null || role.isBlank()) {
            throw new UsernameNotFoundException("Invalid user role.");
        }

        String status = user.getStatus();

        return org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPasswordHash())
                .authorities("ROLE_" + role)
                .accountExpired(false)
                .credentialsExpired(false)
                .accountLocked("LOCKED".equalsIgnoreCase(status))
                .disabled(!"ACTIVE".equalsIgnoreCase(status))
                .build();
    }
}
