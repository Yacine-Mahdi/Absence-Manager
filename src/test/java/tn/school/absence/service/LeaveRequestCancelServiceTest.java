package tn.school.absence.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import tn.school.absence.entity.AbsenceDay;
import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.LeaveRequest;
import tn.school.absence.entity.RequestStatus;
import tn.school.absence.repository.AbsenceDayRepository;
import tn.school.absence.repository.LeaveRequestRepository;
import tn.school.absence.support.IntegrationTest;
import tn.school.absence.support.TestClock;
import tn.school.absence.support.TestData;
import tn.school.absence.support.TestData.SupportTeam;

@IntegrationTest
class LeaveRequestCancelServiceTest {

    @Autowired LeaveRequestCancelService service;
    @Autowired LeaveRequestRepository requests;
    @Autowired AbsenceDayRepository absenceDays;
    @Autowired JdbcTemplate jdbc;
    @Autowired TestData data;
    @Autowired TestClock clock;

    SupportTeam team;

    @BeforeEach
    void seed() {
        team = data.seedSupportTeam();
        clock.setTo(LocalDate.of(2027, 7, 1));
    }

    private LeaveRequest pendingPaid(AppUser requester, LocalDate start, LocalDate end, int workingDays) {
        LeaveRequest r = new LeaveRequest();
        r.setUser(requester);
        r.setTypeCode("PAID");
        r.setStartDate(start);
        r.setEndDate(end);
        r.setWorkingDays(workingDays);
        r.setStatus(RequestStatus.PENDING);
        r.setSubmittedAt(LocalDateTime.of(2027, 6, 20, 9, 0));
        r.setBalanceDeductedDays(BigDecimal.ZERO);
        return requests.save(r);
    }

    private LeaveRequest approvedPaidWithDeduction(AppUser requester) {
        LeaveRequest r = pendingPaid(requester, LocalDate.of(2027, 8, 3), LocalDate.of(2027, 8, 6), 4);
        r.setStatus(RequestStatus.APPROVED);
        r.setDecidedBy(team.nadia());
        r.setDecidedAt(LocalDateTime.of(2027, 6, 21, 9, 0));
        r.setBalanceDeductedDays(new BigDecimal("4"));
        r = requests.save(r);
        requester.setPaidLeaveBalance(new BigDecimal("16.0"));
        absenceDays.save(new AbsenceDay(new AbsenceDay.Key(r.getId(), LocalDate.of(2027, 8, 3)), requester.getId(), team.team().getId(), "PAID"));
        absenceDays.save(new AbsenceDay(new AbsenceDay.Key(r.getId(), LocalDate.of(2027, 8, 4)), requester.getId(), team.team().getId(), "PAID"));
        absenceDays.save(new AbsenceDay(new AbsenceDay.Key(r.getId(), LocalDate.of(2027, 8, 5)), requester.getId(), team.team().getId(), "PAID"));
        absenceDays.save(new AbsenceDay(new AbsenceDay.Key(r.getId(), LocalDate.of(2027, 8, 6)), requester.getId(), team.team().getId(), "PAID"));
        return r;
    }

    @Test
    void pendingCancel_keepsBalanceUnchanged() {
        LeaveRequest request = pendingPaid(team.karim(), LocalDate.of(2027, 8, 6), LocalDate.of(2027, 8, 10), 3);
        BigDecimal before = team.karim().getPaidLeaveBalance();

        var dto = service.cancel(request.getId(), team.karim());

        assertThat(dto.status()).isEqualTo(RequestStatus.CANCELLED);
        assertThat(requests.findById(request.getId()).orElseThrow().getStatus()).isEqualTo(RequestStatus.CANCELLED);
        assertThat(team.karim().getPaidLeaveBalance()).isEqualByComparingTo(before);
        assertThat(absenceDays.findByTeamAndDayBetween(team.team().getId(), LocalDate.of(2027,8,1), LocalDate.of(2027,8,31))).isEmpty();
    }

    @Test
    void approvedCancel_restoresExactDeductedAmountAndDeletesAbsenceDays() {
        LeaveRequest request = approvedPaidWithDeduction(team.karim());
        assertThat(team.karim().getPaidLeaveBalance()).isEqualByComparingTo("16.0");

        service.cancel(request.getId(), team.karim());

        LeaveRequest saved = requests.findById(request.getId()).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(RequestStatus.CANCELLED);
        assertThat(saved.getBalanceDeductedDays()).isEqualByComparingTo("0");
        assertThat(team.karim().getPaidLeaveBalance()).isEqualByComparingTo("20.0");
        assertThat(absenceDays.findByTeamAndDayBetween(team.team().getId(), LocalDate.of(2027,8,1), LocalDate.of(2027,8,31))).isEmpty();
    }

    @Test
    void doubleCancel_returns409() {
        LeaveRequest request = pendingPaid(team.karim(), LocalDate.of(2027, 8, 6), LocalDate.of(2027, 8, 10), 3);
        service.cancel(request.getId(), team.karim());

        assertThatThrownBy(() -> service.cancel(request.getId(), team.karim()))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(409));
    }

    @Test
    void cancelByOtherEmployee_returns404() {
        LeaveRequest request = pendingPaid(team.karim(), LocalDate.of(2027, 8, 6), LocalDate.of(2027, 8, 10), 3);

        assertThatThrownBy(() -> service.cancel(request.getId(), team.sonia()))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(404));
    }

    @Test
    void hrMayCancelOnBehalf_andAuditIsWritten() {
        LeaveRequest request = pendingPaid(team.karim(), LocalDate.of(2027, 8, 6), LocalDate.of(2027, 8, 10), 3);

        service.cancel(request.getId(), team.omar());

        Integer audits = jdbc.queryForObject(
                "select count(*) from audit_logs where action='CANCEL' and entity_id=? and actor_id=?",
                Integer.class, request.getId(), team.omar().getId());
        assertThat(audits).isEqualTo(1);
    }
}
