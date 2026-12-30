package tn.school.absence.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import tn.school.absence.entity.AbsenceDay;
import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.LeaveRequest;
import tn.school.absence.entity.RequestStatus;
import tn.school.absence.entity.Role;
import tn.school.absence.entity.Team;
import tn.school.absence.repository.AbsenceDayRepository;
import tn.school.absence.repository.HolidayRepository;
import tn.school.absence.repository.TeamRepository;
import tn.school.absence.repository.UserRepository;
import tn.school.absence.web.dto.CoverageDayDto;

@ExtendWith(MockitoExtension.class)
class CoverageAlertServiceTest {

    @Mock private UserRepository users;
    @Mock private TeamRepository teams;
    @Mock private AbsenceDayRepository absenceDays;
    @Mock private HolidayRepository holidays;

    private CoverageAlertService service;

    @BeforeEach
    void setUp() {
        service = new CoverageAlertService(users, teams, absenceDays, holidays);
    }

    private AppUser user(Long id, Long teamId) {
        AppUser u = new AppUser();
        ReflectionTestUtils.setField(u, "id", id);
        u.setFullName("User " + id);
        u.setEmail("u" + id + "@company.tn");
        u.setRole(Role.EMPLOYEE);
        u.setTeamId(teamId);
        return u;
    }

    private LeaveRequest request(AppUser requester) {
        LeaveRequest r = new LeaveRequest();
        ReflectionTestUtils.setField(r, "id", 7L);
        r.setUser(requester);
        r.setStartDate(LocalDate.of(2026, 7, 28)); // Tue
        r.setEndDate(LocalDate.of(2026, 7, 30));   // Thu
        r.setWorkingDays(3);
        r.setStatus(RequestStatus.PENDING);
        r.setTypeCode("PAID");
        return r;
    }

    @Test
    void alertsFor_pendingRequestIncludesCandidateAndCountsOnlyWorkingDays() {
        AppUser requester = user(2L, 1L);
        Team team = new Team();
        ReflectionTestUtils.setField(team, "id", 1L);
        team.setMinStaff(3);
        when(teams.findById(1L)).thenReturn(java.util.Optional.of(team));
        when(users.findByTeamId(1L)).thenReturn(List.of(user(2L,1L), user(3L,1L), user(4L,1L), user(5L,1L)));
        when(absenceDays.findByTeamAndDayBetween(1L, LocalDate.of(2026,7,28), LocalDate.of(2026,7,30)))
                .thenReturn(List.of(new AbsenceDay(new AbsenceDay.Key(9L, LocalDate.of(2026,7,28)), 3L, 1L, "PAID")));
        when(holidays.findByHolidayDateBetweenOrderByHolidayDateAsc(LocalDate.of(2026,7,28), LocalDate.of(2026,7,30)))
                .thenReturn(List.of());

        List<CoverageDayDto> alerts = service.alertsFor(request(requester));

        // day 28: 4-2 (existing+candidate)=2 < 3 => alert; day 29: 4-1(candidate)=3 ok; day 30: 3 ok
        assertEquals(1, alerts.size());
        assertEquals(LocalDate.of(2026,7,28), alerts.get(0).date());
        assertEquals(2, alerts.get(0).present());
        assertEquals(3, alerts.get(0).required());
    }
}
