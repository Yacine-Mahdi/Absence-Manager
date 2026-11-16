package tn.school.absence.config;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.Role;
import tn.school.absence.repository.UserRepository;

/**
 * Creates the first HR account when the users table is empty.
 * Runs in every profile, so a fresh database always has someone who can log in.
 * The password comes from ADMIN_INITIAL_PASSWORD (with a local-dev fallback in
 * application.yml). Changing it later has no effect once a user exists.
 */
@Component
@Order(1)
public class BootstrapAdmin implements CommandLineRunner {

    static final String ADMIN_EMAIL = "omar@company.tn";
    static final String ADMIN_NAME = "Omar";

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final Clock clock;
    private final String initialPassword;

    public BootstrapAdmin(UserRepository users, PasswordEncoder encoder, Clock clock,
                          @Value("${app.bootstrap.admin-password}") String initialPassword) {
        this.users = users;
        this.encoder = encoder;
        this.clock = clock;
        this.initialPassword = initialPassword;
    }

    @Override
    public void run(String... args) {
        if (users.count() > 0) return;
        if (initialPassword == null || initialPassword.isBlank()) {
            throw new IllegalStateException(
                "ADMIN_INITIAL_PASSWORD must be set when the users table is empty");
        }

        AppUser admin = new AppUser();
        admin.setEmail(ADMIN_EMAIL);
        admin.setFullName(ADMIN_NAME);
        admin.setPasswordHash(encoder.encode(initialPassword));
        admin.setRole(Role.HR);
        admin.setTeamId(null);
        admin.setPaidLeaveBalance(BigDecimal.ZERO);
        admin.setHireDate(LocalDate.now(clock).minusYears(10));
        admin.setActive(true);
        users.save(admin);
    }
}
