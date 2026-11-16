package tn.school.absence.config;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.Holiday;
import tn.school.absence.entity.Role;
import tn.school.absence.entity.Team;
import tn.school.absence.repository.HolidayRepository;
import tn.school.absence.repository.TeamRepository;
import tn.school.absence.repository.UserRepository;

/**
 * DEV ONLY (profile "dev"): loads the Scenario 1 team, demo users and holidays.
 * Omar (HR) is created by {@link BootstrapAdmin} before this runner, in every profile.
 * Passwords are hashed with BCrypt at startup, so no hash is stored in the repo.
 * TODO (Sprint 2): add the approved August 2026 leaves of Karim and Paul once the
 * leave_requests table exists (they drive the "rotation" score in Scenario 5).
 */
@Component
@Profile("dev")
@Order(2)
public class DevDataSeeder implements CommandLineRunner {

    /** Local development password, documented in the README. Never reuse elsewhere. */
    static final String DEV_PASSWORD = "ChangeMe-dev1";

    private final UserRepository users;
    private final TeamRepository teams;
    private final HolidayRepository holidays;
    private final PasswordEncoder encoder;
    private final Clock clock;

    public DevDataSeeder(UserRepository users, TeamRepository teams, HolidayRepository holidays,
                         PasswordEncoder encoder, Clock clock) {
        this.users = users;
        this.teams = teams;
        this.holidays = holidays;
        this.encoder = encoder;
        this.clock = clock;
    }

    @Override
    public void run(String... args) {
        // Only seed when the startup bootstrap just created Omar in an empty database.
        // This keeps dev data from leaking into a database that already has users.
        boolean onlyBootstrapAdmin = users.count() == 1
            && users.findByEmail(BootstrapAdmin.ADMIN_EMAIL).isPresent();
        if (!onlyBootstrapAdmin) return;

        Team support = new Team();
        support.setName("Support");
        support.setMinStaff(4);
        support = teams.save(support);

        add("nadia@company.tn", "Nadia", Role.MANAGER, support.getId(), "18", 8);
        add("lea@company.tn", "Léa", Role.EMPLOYEE, support.getId(), "10", 2);
        add("karim@company.tn", "Karim", Role.EMPLOYEE, support.getId(), "20", 6);
        add("sonia@company.tn", "Sonia", Role.EMPLOYEE, support.getId(), "12", 3);
        add("paul@company.tn", "Paul", Role.EMPLOYEE, support.getId(), "5", 1);

        holiday(LocalDate.of(2027, 7, 25), "Fête de la République");
        holiday(LocalDate.of(2027, 8, 13), "Fête de la Femme");
    }

    private void add(String email, String name, Role role, Long teamId, String balance, int seniorityYears) {
        AppUser u = new AppUser();
        u.setEmail(email);
        u.setFullName(name);
        u.setPasswordHash(encoder.encode(DEV_PASSWORD));
        u.setRole(role);
        u.setTeamId(teamId);
        u.setPaidLeaveBalance(new BigDecimal(balance));
        u.setHireDate(LocalDate.now(clock).minusYears(seniorityYears));
        u.setActive(true);
        users.save(u);
    }

    private void holiday(LocalDate date, String label) {
        Holiday h = new Holiday();
        h.setHolidayDate(date);
        h.setLabel(label);
        holidays.save(h);
    }
}
