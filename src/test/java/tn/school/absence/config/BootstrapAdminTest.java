package tn.school.absence.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.Role;
import tn.school.absence.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class BootstrapAdminTest {

    private static final String PASSWORD = "initial-secret";
    private static final Clock CLOCK =
        Clock.fixed(Instant.parse("2027-01-15T10:00:00Z"), ZoneId.of("Africa/Tunis"));

    @Mock UserRepository users;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();

    @Test
    void createsOmarWhenUsersTableIsEmpty() {
        when(users.count()).thenReturn(0L);

        new BootstrapAdmin(users, encoder, CLOCK, PASSWORD).run();

        ArgumentCaptor<AppUser> saved = ArgumentCaptor.forClass(AppUser.class);
        verify(users).save(saved.capture());
        AppUser admin = saved.getValue();
        assertEquals("omar@company.tn", admin.getEmail());
        assertEquals("Omar", admin.getFullName());
        assertEquals(Role.HR, admin.getRole());
        assertNull(admin.getTeamId());
        assertTrue(admin.isActive());
        assertEquals(0, admin.getPaidLeaveBalance().signum());
        assertEquals(LocalDate.of(2017, 1, 15), admin.getHireDate());
        assertTrue(encoder.matches(PASSWORD, admin.getPasswordHash()));
        assertNotEquals(PASSWORD, admin.getPasswordHash());
    }

    @Test
    void doesNothingWhenAUserAlreadyExists() {
        when(users.count()).thenReturn(1L);

        new BootstrapAdmin(users, encoder, CLOCK, PASSWORD).run();

        verify(users, never()).save(any());
    }

    @Test
    void refusesToCreateAdminWithoutAPassword() {
        when(users.count()).thenReturn(0L);

        BootstrapAdmin admin = new BootstrapAdmin(users, encoder, CLOCK, " ");

        assertThrows(IllegalStateException.class, admin::run);
        verify(users, never()).save(any());
    }
}
