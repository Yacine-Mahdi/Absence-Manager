package tn.school.absence.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import tn.school.absence.entity.AbsenceDay;
import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.LeaveRequest;
import tn.school.absence.entity.LeaveType;
import tn.school.absence.entity.RequestStatus;
import tn.school.absence.entity.Role;
import tn.school.absence.entity.Team;
import tn.school.absence.repository.AbsenceDayRepository;
import tn.school.absence.repository.LeaveRequestRepository;
import tn.school.absence.repository.LeaveTypeRepository;
import tn.school.absence.repository.TeamRepository;
import tn.school.absence.repository.UserRepository;
import tn.school.absence.web.dto.CoverageDayDto;
import tn.school.absence.web.dto.InboxItemDto;
import tn.school.absence.web.dto.LeaveRequestDto;
import tn.school.absence.web.dto.TeamAbsenceDto;

@ExtendWith(MockitoExtension.class)
class LeaveRequestReadServiceTest {

    @Mock private LeaveRequestRepository requests;
    @Mock private LeaveTypeRepository leaveTypes;
    @Mock private AbsenceDayRepository absenceDays;
    @Mock private TeamRepository teams;
    @Mock private UserRepository users;
    @Mock private CoverageAlertService coverageAlerts;

    private LeaveRequestReadService service;

    @BeforeEach
    void setUp() {
        service = new LeaveRequestReadService(
                requests, leaveTypes, absenceDays, teams, users,
                new LeaveRequestMapper(), new TeamAbsenceMapper(), coverageAlerts
        );
    }

    private AppUser user(Long id, String email, Role role, Long teamId) {
        AppUser u = new AppUser();
        ReflectionTestUtils.setField(u, "id", id);
        u.setEmail(email);
        u.setFullName("User " + id);
        u.setRole(role);
        u.setTeamId(teamId);
        return u;
    }

    private LeaveRequest request(AppUser requester, Long id, RequestStatus status) {
        LeaveRequest r = new LeaveRequest();
        ReflectionTestUtils.setField(r, "id", id);
        r.setUser(requester);
        r.setTypeCode("SICK");
        r.setStartDate(LocalDate.of(2027, 5, 10));
        r.setEndDate(LocalDate.of(2027, 5, 11));
        r.setWorkingDays(2);
        r.setStatus(status);
        r.setSubmittedAt(LocalDateTime.of(2027, 5, 9, 9, 0));
        r.setJustificationProvided(true);
        r.setJustificationRef("DOC-123");
        return r;
    }

    @Test
    void get_otherUserReturns404() {
        AppUser requester = user(2L, "lea@company.tn", Role.EMPLOYEE, 3L);
        AppUser colleague = user(5L, "tom@company.tn", Role.EMPLOYEE, 3L);
        when(requests.findById(7L)).thenReturn(Optional.of(request(requester, 7L, RequestStatus.PENDING)));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.get(7L, colleague));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void get_requesterManagerAndHrSeeReference() {
        AppUser requester = user(2L, "lea@company.tn", Role.EMPLOYEE, 3L);
        LeaveRequest request = request(requester, 7L, RequestStatus.PENDING);
        when(requests.findById(7L)).thenReturn(Optional.of(request));

        assertEquals("DOC-123", service.get(7L, requester).justificationRef());
        assertEquals("DOC-123", service.get(7L, user(4L, "nadia@company.tn", Role.MANAGER, 3L))
                .justificationRef());
        assertEquals("DOC-123", service.get(7L, user(1L, "omar@company.tn", Role.HR, null))
                .justificationRef());
    }

    @Test
    void inbox_managerExcludesOwnRequestsAndIncludesCoverageAlerts() {
        AppUser manager = user(4L, "nadia@company.tn", Role.MANAGER, 3L);
        AppUser requester = user(2L, "lea@company.tn", Role.EMPLOYEE, 3L);
        LeaveRequest otherRequest = request(requester, 7L, RequestStatus.PENDING);
        LeaveRequest ownRequest = request(manager, 8L, RequestStatus.PENDING);
        when(requests.findByTeamAndStatus(3L, RequestStatus.PENDING))
                .thenReturn(List.of(otherRequest, ownRequest));
        when(coverageAlerts.alertsFor(otherRequest))
                .thenReturn(List.of(new CoverageDayDto(LocalDate.of(2027, 5, 10), 2, 3)));

        List<InboxItemDto> inbox = service.inbox(manager, null);

        assertEquals(1, inbox.size());
        assertEquals(7L, inbox.get(0).request().id());
        assertEquals("DOC-123", inbox.get(0).request().justificationRef());
        assertEquals(1, inbox.get(0).coverageAlerts().size());
        assertEquals(2, inbox.get(0).coverageAlerts().get(0).present());
        assertEquals(3, inbox.get(0).coverageAlerts().get(0).required());
    }

    @Test
    void inbox_hrGetsManagerRequests() {
        AppUser hr = user(1L, "omar@company.tn", Role.HR, null);
        AppUser manager = user(4L, "nadia@company.tn", Role.MANAGER, 3L);
        AppUser employee = user(2L, "lea@company.tn", Role.EMPLOYEE, 3L);
        LeaveRequest managerRequest = request(manager, 7L, RequestStatus.PENDING);
        LeaveRequest employeeRequest = request(employee, 9L, RequestStatus.PENDING);
        Team team = new Team();
        ReflectionTestUtils.setField(team, "id", 3L);
        when(teams.findAll()).thenReturn(List.of(team));
        when(requests.findByTeamAndStatus(3L, RequestStatus.PENDING))
                .thenReturn(List.of(managerRequest, employeeRequest));
        when(coverageAlerts.alertsFor(managerRequest)).thenReturn(List.of());

        List<InboxItemDto> inbox = service.inbox(hr, null);

        assertEquals(1, inbox.size());
        assertEquals(4L, inbox.get(0).request().userId());
        assertEquals("DOC-123", inbox.get(0).request().justificationRef());
    }

    @Test
    void myRequests_nullStatusLoadsAllOfViewer() {
        AppUser viewer = user(2L, "lea@company.tn", Role.EMPLOYEE, 3L);
        when(requests.findByUserIdOrderBySubmittedAtDesc(2L))
                .thenReturn(List.of(request(viewer, 7L, RequestStatus.PENDING)));

        List<LeaveRequestDto> result = service.myRequests(viewer, null);

        assertEquals(1, result.size());
        assertEquals(7L, result.get(0).id());
        assertEquals("DOC-123", result.get(0).justificationRef());
    }

    @Test
    void teamAbsences_ignoresTeamIdForNonHrAndMasksConfidentialType() {
        AppUser viewer = user(5L, "tom@company.tn", Role.EMPLOYEE, 3L);
        AppUser requester = user(2L, "lea@company.tn", Role.EMPLOYEE, 3L);
        requester.setFullName("L?a");
        LocalDate day = LocalDate.of(2027, 5, 10);
        AbsenceDay absence = new AbsenceDay(new AbsenceDay.Key(7L, day), 2L, 3L, "MEDICAL");
        LeaveType medical = new LeaveType();
        ReflectionTestUtils.setField(medical, "code", "MEDICAL");
        ReflectionTestUtils.setField(medical, "confidential", true);
        when(absenceDays.findByTeamAndDayBetween(3L, day, day)).thenReturn(List.of(absence));
        when(users.findAllById(List.of(2L))).thenReturn(List.of(requester));
        when(leaveTypes.findAll()).thenReturn(List.of(medical));

        List<TeamAbsenceDto> result = service.teamAbsences(viewer, 99L, day, day);

        assertEquals(1, result.size());
        assertEquals("ABSENT", result.get(0).typeCode());
        assertEquals("L?a", result.get(0).userFullName());
    }

    @Test
    void teamAbsences_periodOver92DaysReturns400() {
        AppUser viewer = user(5L, "tom@company.tn", Role.EMPLOYEE, 3L);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.teamAbsences(viewer, null,
                        LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 1)));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }
}
