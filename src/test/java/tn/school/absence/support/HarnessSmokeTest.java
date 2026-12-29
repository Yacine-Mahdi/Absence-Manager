package tn.school.absence.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import tn.school.absence.entity.Role;
import tn.school.absence.repository.HolidayRepository;
import tn.school.absence.repository.UserRepository;
import tn.school.absence.storage.FileStorage;
import tn.school.absence.storage.InMemoryFileStorage;

@IntegrationTest
class HarnessSmokeTest {

    @Autowired JdbcTemplate jdbc;
    @Autowired TestData data;
    @Autowired UserRepository users;
    @Autowired HolidayRepository holidays;
    @Autowired Clock clock;
    @Autowired TestClock testClock;
    @Autowired FileStorage storage;

    @Test
    void flywayAppliedTheBaselineMigration() {
        Integer applied = jdbc.queryForObject(
            "SELECT COUNT(*) FROM flyway_schema_history WHERE version = ? AND success = TRUE",
            Integer.class, "202611051500");
        assertEquals(1, applied);
        assertEquals(5, jdbc.queryForObject("SELECT COUNT(*) FROM leave_types", Integer.class));
    }

    @Test
    void seedSupportTeamMatchesTheScenarioTable() {
        TestData.SupportTeam s = data.seedSupportTeam();

        assertEquals(4, s.team().getMinStaff());
        assertEquals(Role.HR, s.omar().getRole());
        assertEquals(Role.MANAGER, s.nadia().getRole());
        assertEquals(5, users.findByTeamId(s.team().getId()).size());
        assertBalance("18", s.nadia().getPaidLeaveBalance());
        assertBalance("10", s.lea().getPaidLeaveBalance());
        assertBalance("20", s.karim().getPaidLeaveBalance());
        assertBalance("12", s.sonia().getPaidLeaveBalance());
        assertBalance("5", s.paul().getPaidLeaveBalance());
        assertEquals(LocalDate.of(2019, 6, 1), s.nadia().getHireDate());
        assertTrue(holidays.existsById(LocalDate.of(2027, 8, 13)));
        assertTrue(holidays.existsById(LocalDate.of(2027, 7, 25)));
    }

    @Test
    void servicesGetTheFixedClockAndTestsCanMoveIt() {
        assertSame(testClock, clock);
        assertEquals(LocalDate.of(2027, 6, 1), LocalDate.now(clock));

        testClock.setTo(LocalDate.of(2027, 8, 2));
        assertEquals(LocalDate.of(2027, 8, 2), LocalDate.now(clock));
    }

    @Test
    void storageIsInMemory() {
        assertTrue(storage instanceof InMemoryFileStorage);
    }

    private static void assertBalance(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }
}
