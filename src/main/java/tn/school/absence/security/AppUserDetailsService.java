package tn.school.absence.security;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import tn.school.absence.repository.UserRepository;

/** Tells Spring Security how to load a user (by email) and which role they have. */
@Service
public class AppUserDetailsService implements UserDetailsService {

    private final UserRepository users;

    public AppUserDetailsService(UserRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        var u = users.findByEmail(email)
            .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
        return User.withUsername(u.getEmail())
            .password(u.getPasswordHash())
            .roles(u.getRole().name())          // becomes ROLE_HR, ROLE_MANAGER, ROLE_EMPLOYEE
            .disabled(!u.isActive())
            .build();
    }
}
