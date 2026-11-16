package tn.school.absence.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.Holiday;
import tn.school.absence.entity.Role;
import tn.school.absence.entity.Team;
import tn.school.absence.repository.HolidayRepository;
import tn.school.absence.repository.TeamRepository;
import tn.school.absence.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class DevDataSeederTest {

    private static final Clock CLOCK =
        Clock.fixed(Instant.parse("2027-01-15T10:00:00Z"), ZoneId.of("Africa/Tunis"));

    @Mock UserRepository users;
    @Mock TeamRepository teams;
    @Mock HolidayRepository holidays;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();

    private DevDataSeeder seeder() {
        return new DevDataSeeder(users, teams, holidays, encoder, CLOCK);
    }

    @Test
    void skipsWhenDevDataAlreadyExists() {
        when(users.count()).thenReturn(6L);

        seeder().run();

        verify(teams, never()).save(any());
        verify(users, never()).save(any());
        verify(holidays, never()).save(any());
    }

    @Test
    void skipsWhenTheOnlyUserIsNotTheBootstrapAdmin() {
        when(users.count()).thenReturn(1L);
        when(users.findByEmail(BootstrapAdmin.ADMIN_EMAIL)).thenReturn(Optional.empty());

        seeder().run();

        verify(teams, never()).save(any());
        verify(users, never()).save(any());
        verify(holidays, never()).save(any());
    }

    @Test
    void seedsTeamDemoUsersAndHolidaysAfterBootstrapCreatedOmar() {
        when(users.count()).thenReturn(1L);
        when(users.findByEmail(BootstrapAdmin.ADMIN_EMAIL)).thenReturn(Optional.of(new AppUser()));
        when(teams.save(any(Team.class))).thenAnswer(invocation -> invocation.getArgument(0));

        seeder().run();

        ArgumentCaptor<Team> team = ArgumentCaptor.forClass(Team.class);
        verify(teams).save(team.capture());
        assertEquals("Support", team.getValue().getName());
        assertEquals(4, team.getValue().getMinStaff());

        ArgumentCaptor<AppUser> savedUsers = ArgumentCaptor.forClass(AppUser.class);
        verify(users, times(5)).save(savedUsers.capture());
        List<AppUser> demoUsers = savedUsers.getAllValues();
        assertEquals(List.of(
            "nadia@company.tn", "lea@company.tn", "karim@company.tn",
            "sonia@company.tn", "paul@company.tn"),
            demoUsers.stream().map(AppUser::getEmail).toList());
        assertFalse(demoUsers.stream().anyMatch(u -> BootstrapAdmin.ADMIN_EMAIL.equals(u.getEmail())));
        assertEquals(Role.MANAGER, demoUsers.get(0).getRole());
        assertEquals(List.of("18", "10", "20", "12", "5"),
            demoUsers.stream().map(u -> u.getPaidLeaveBalance().toPlainString()).toList());
        assertEquals(List.of(
            LocalDate.of(2019, 1, 15), LocalDate.of(2025, 1, 15),
            LocalDate.of(2021, 1, 15), LocalDate.of(2024, 1, 15),
            LocalDate.of(2026, 1, 15)),
            demoUsers.stream().map(AppUser::getHireDate).toList());
        demoUsers.forEach(user -> {
            assertTrue(encoder.matches(DevDataSeeder.DEV_PASSWORD, user.getPasswordHash()));
            assertTrue(user.isActive());
        });

        ArgumentCaptor<Holiday> savedHolidays = ArgumentCaptor.forClass(Holiday.class);
        verify(holidays, times(2)).save(savedHolidays.capture());
        assertEquals(List.of(LocalDate.of(2027, 7, 25), LocalDate.of(2027, 8, 13)),
            savedHolidays.getAllValues().stream().map(Holiday::getHolidayDate).toList());
    }
}
