package tn.school.absence.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

import java.time.*;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import tn.school.absence.domain.rule.*;
import tn.school.absence.entity.*;
import tn.school.absence.repository.*;
import tn.school.absence.web.dto.LeaveRequestCreate;

class LeaveRequestServiceTest {

    UserRepository users = mock(UserRepository.class);
    LeaveTypeRepository types = mock(LeaveTypeRepository.class);
    LeaveRequestRepository requests = mock(LeaveRequestRepository.class);
    ConflictLogRepository conflicts = mock(ConflictLogRepository.class);
    WorkingDayService workingDays = mock(WorkingDayService.class);
    RuleChecker ruleChecker = mock(RuleChecker.class);
    AuditService audit = mock(AuditService.class);
    NotificationService notifications = mock(NotificationService.class);
    Clock clock = Clock.fixed(Instant.parse("2027-06-01T09:00:00Z"), ZoneOffset.UTC);

    LeaveRequestService service = new LeaveRequestService(users, types, requests, conflicts,
            workingDays, ruleChecker, audit, notifications, clock);

    AppUser user = mock(AppUser.class);
    LocalDate monday = LocalDate.of(2027, 6, 7);
    LocalDate friday = LocalDate.of(2027, 6, 11);

    @BeforeEach
    void setUp() {
        when(user.getId()).thenReturn(1L);
        when(user.getRole()).thenReturn(Role.EMPLOYEE);
        when(users.findById(1L)).thenReturn(Optional.of(user));
        LeaveType paid = mock(LeaveType.class);
        when(paid.getCode()).thenReturn("PAID");
        when(paid.getMaxConsecutiveWorkingDays()).thenReturn(null);
        when(types.findById("PAID")).thenReturn(Optional.of(paid));
        when(workingDays.countWorkingDays(any(), any())).thenReturn(5);
        when(requests.save(any())).thenAnswer(i -> i.getArgument(0));
        when(user.getPaidLeaveBalance()).thenReturn(java.math.BigDecimal.TEN);
    }

    private LeaveRequestCreate body(String type, LocalDate start, LocalDate end) {
        return new LeaveRequestCreate(type, start, end, false, null);
    }

    private void assertStatus(int status, LeaveRequestCreate body) {
        var e = assertThrows(ResponseStatusException.class, () -> service.submit(1L, body));
        assertEquals(status, e.getStatusCode().value());
        verify(requests, never()).save(any());
    }

    @Test
    void hrGets403() {
        when(user.getRole()).thenReturn(Role.HR);
        assertStatus(403, body("PAID", monday, friday));
    }

    @Test
    void endBeforeStartGets400() {
        assertStatus(400, body("PAID", friday, monday));
    }

    @Test
    void unknownTypeGets400() {
        assertStatus(400, body("NOPE", monday, friday));
    }

    @Test
    void weekendGets400() {
        assertStatus(400, body("PAID", LocalDate.of(2027, 6, 5), LocalDate.of(2027, 6, 6)));
    }

    @Test
    void noWorkingDayGets400() {
        when(workingDays.countWorkingDays(any(), any())).thenReturn(0);
        assertStatus(400, body("PAID", monday, monday));
    }

    @Test
    void validRequestIsPending() {
        when(ruleChecker.check(any())).thenReturn(List.of());

        var result = service.submit(1L, body("PAID", monday, friday));

        assertEquals(RequestStatus.PENDING, result.request().status());
        verify(audit).record(any(), any(), any(), any(), any(), any());
        verify(notifications).requestReceived(any());
        verify(conflicts, never()).save(any());
    }

    @Test
    void brokenRuleIsSavedRejected() {
        when(ruleChecker.check(any())).thenReturn(
                List.of(Violation.blocking(RuleCode.NOTICE_PERIOD, "too late")));

        var result = service.submit(1L, body("PAID", monday, friday));

        assertEquals("NOTICE_PERIOD", result.error().rule());
        verify(requests).save(argThat(r -> r.getStatus() == RequestStatus.REJECTED
                && "NOTICE_PERIOD".equals(r.getRejectionRule())));
        verify(conflicts).save(any());
        verify(audit).record(any(), any(), any(), any(), any(), any());
        verify(notifications, never()).requestReceived(any());
    }
}