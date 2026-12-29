package tn.school.absence.support;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.Holiday;
import tn.school.absence.entity.Role;
import tn.school.absence.entity.Team;
import tn.school.absence.repository.HolidayRepository;
import tn.school.absence.repository.TeamRepository;
import tn.school.absence.repository.UserRepository;

public class TestData {

    public static final String PASSWORD = "Test-pass1";

    public record SupportTeam(Team team, AppUser omar, AppUser nadia, AppUser lea,
                              AppUser karim, AppUser sonia, AppUser paul) {}

    private final UserRepository users;
    private final TeamRepository teams;
    private final HolidayRepository holidays;
    private final PasswordEncoder encoder;
    private final Clock clock;
    private String passwordHash;

    public TestData(UserRepository users, TeamRepository teams, HolidayRepository holidays,
                    PasswordEncoder encoder, Clock clock) {
        this.users = users;
        this.teams = teams;
        this.holidays = holidays;
        this.encoder = encoder;
        this.clock = clock;
    }

    /** The table of docs/scenarios.md: team Support (min staff 4), its 6 people and the 2027 holidays. */
    public SupportTeam seedSupportTeam() {
        Team support = team("Support", 4);
        // BootstrapAdmin already created Omar at startup, outside the test transaction.
        AppUser omar = users.findByEmail(emailOf("Omar")).orElseGet(() -> hr("Omar"));
        AppUser nadia = manager(support, "Nadia", "18", 8);
        AppUser lea = employee(support, "Léa", "10", 2);
        AppUser karim = employee(support, "Karim", "20", 6);
        AppUser sonia = employee(support, "Sonia", "12", 3);
        AppUser paul = employee(support, "Paul", "5", 1);
        holiday(LocalDate.of(2027, 7, 25), "Fête de la République");
        holiday(LocalDate.of(2027, 8, 13), "Fête de la Femme");
        return new SupportTeam(support, omar, nadia, lea, karim, sonia, paul);
    }

    public Team team(String name, int minStaff) {
        Team team = new Team();
        team.setName(name);
        team.setMinStaff(minStaff);
        return teams.save(team);
    }

    public AppUser employee(Team team, String name, String balance, int hireYears) {
        return user(name, Role.EMPLOYEE, team.getId(), balance, hireYears);
    }

    public AppUser manager(Team team, String name, String balance, int hireYears) {
        return user(name, Role.MANAGER, team.getId(), balance, hireYears);
    }

    public AppUser hr(String name) {
        return user(name, Role.HR, null, "0", 10);
    }

    public Holiday holiday(LocalDate date, String label) {
        Holiday holiday = new Holiday();
        holiday.setHolidayDate(date);
        holiday.setLabel(label);
        return holidays.save(holiday);
    }

    /** "Léa" -> "lea@company.tn", the same addresses as the dev seed. */
    public static String emailOf(String name) {
        String ascii = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return ascii.toLowerCase(Locale.ROOT).replace(' ', '.') + "@company.tn";
    }

    private AppUser user(String name, Role role, Long teamId, String balance, int hireYears) {
        AppUser user = new AppUser();
        user.setEmail(emailOf(name));
        user.setFullName(name);
        user.setPasswordHash(passwordHash());
        user.setRole(role);
        user.setTeamId(teamId);
        user.setPaidLeaveBalance(new BigDecimal(balance));
        user.setHireDate(LocalDate.now(clock).minusYears(hireYears));
        user.setActive(true);
        return users.save(user);
    }

    // BCrypt is slow on purpose; hash the shared test password once.
    private String passwordHash() {
        if (passwordHash == null) passwordHash = encoder.encode(PASSWORD);
        return passwordHash;
    }
}
