package tn.school.absence.config;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import tn.school.absence.domain.calc.WorkingDayCalculator;
import tn.school.absence.entity.AbsenceDay;
import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.Holiday;
import tn.school.absence.entity.LeaveRequest;
import tn.school.absence.entity.RequestStatus;
import tn.school.absence.entity.Role;
import tn.school.absence.entity.Team;
import tn.school.absence.repository.AbsenceDayRepository;
import tn.school.absence.repository.HolidayRepository;
import tn.school.absence.repository.LeaveRequestRepository;
import tn.school.absence.repository.TeamRepository;
import tn.school.absence.repository.UserRepository;

/**
 * DEV ONLY (profile "dev"): loads the Scenario 1 team, demo users and holidays.
 * Omar (HR) is created by {@link BootstrapAdmin} before this runner, in every profile.
 * Passwords are hashed with BCrypt at startup, so no hash is stored in the repo.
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
    private final LeaveRequestRepository requests;
    private final AbsenceDayRepository absenceDays;
    private final PasswordEncoder encoder;
    private final Clock clock;

    public DevDataSeeder(UserRepository users, TeamRepository teams, HolidayRepository holidays,
                         LeaveRequestRepository requests, AbsenceDayRepository absenceDays,
                         PasswordEncoder encoder, Clock clock) {
        this.users = users;
        this.teams = teams;
        this.holidays = holidays;
        this.requests = requests;
        this.absenceDays = absenceDays;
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

        AppUser nadia = add("nadia@company.tn", "Nadia", Role.MANAGER, support.getId(), "18", 8);
        add("lea@company.tn", "Léa", Role.EMPLOYEE, support.getId(), "10", 2);
        AppUser karim = add("karim@company.tn", "Karim", Role.EMPLOYEE, support.getId(), "20", 6);
        add("sonia@company.tn", "Sonia", Role.EMPLOYEE, support.getId(), "12", 3);
        AppUser paul = add("paul@company.tn", "Paul", Role.EMPLOYEE, support.getId(), "5", 1);

        holiday(LocalDate.of(2027, 7, 25), "Fête de la République");
        holiday(LocalDate.of(2027, 8, 13), "Fête de la Femme");

        // Last year's leaves: they set rotation = 0 for Karim and Paul in August 2027 (Scenario 5).
        // Balances stay as in docs/scenarios.md, which are the balances AFTER these leaves.
        approvedPaidLeave(karim, nadia, LocalDate.of(2026, 8, 10), LocalDate.of(2026, 8, 14));
        approvedPaidLeave(paul, nadia, LocalDate.of(2026, 8, 17), LocalDate.of(2026, 8, 21));
    }

    private AppUser add(String email, String name, Role role, Long teamId, String balance, int seniorityYears) {
        AppUser u = new AppUser();
        u.setEmail(email);
        u.setFullName(name);
        u.setPasswordHash(encoder.encode(DEV_PASSWORD));
        u.setRole(role);
        u.setTeamId(teamId);
        u.setPaidLeaveBalance(new BigDecimal(balance));
        u.setHireDate(LocalDate.now(clock).minusYears(seniorityYears));
        u.setActive(true);
        return users.save(u);
    }

    private void approvedPaidLeave(AppUser employee, AppUser manager, LocalDate start, LocalDate end) {
        // No 2026 holidays are seeded, so only weekends are skipped (5 days each, as in the plan).
        WorkingDayCalculator calendar = new WorkingDayCalculator(Set.of());
        List<LocalDate> days = start.datesUntil(end.plusDays(1)).filter(calendar::isWorkingDay).toList();

        LeaveRequest r = new LeaveRequest();
        r.setUser(employee);
        r.setTypeCode("PAID");
        r.setStartDate(start);
        r.setEndDate(end);
        r.setWorkingDays(days.size());
        r.setStatus(RequestStatus.APPROVED);
        r.setSubmittedAt(start.minusMonths(1).atTime(9, 0));
        r.setDecidedBy(manager);
        r.setDecidedAt(start.minusMonths(1).plusDays(1).atTime(10, 0));
        r = requests.save(r);

        for (LocalDate day : days) {
            absenceDays.save(new AbsenceDay(new AbsenceDay.Key(r.getId(), day),
                employee.getId(), employee.getTeamId(), "PAID"));
        }
    }

    private void holiday(LocalDate date, String label) {
        Holiday h = new Holiday();
        h.setHolidayDate(date);
        h.setLabel(label);
        holidays.save(h);
    }
}
