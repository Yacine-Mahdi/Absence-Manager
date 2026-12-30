package tn.school.absence.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.server.ResponseStatusException;

import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.RequestStatus;
import tn.school.absence.entity.Team;
import tn.school.absence.support.IntegrationTest;
import tn.school.absence.support.TestClock;
import tn.school.absence.support.TestData;
import tn.school.absence.support.TestData.SupportTeam;
import tn.school.absence.web.dto.LeaveRequestCreate;
import tn.school.absence.web.dto.TeamAbsenceDto;

@IntegrationTest
class DataLevelSecurityTest {

    @Autowired
    private LeaveRequestService submissions;
    @Autowired
    private LeaveRequestReadService readService;
    @Autowired
    private LeaveRequestCancelService cancelService;
    @Autowired
    private RequestDecisionService decisions;
    @Autowired
    private TestData data;
    @Autowired
    private TestClock clock;

    private SupportTeam team;
    private AppUser otherManager;

    @BeforeEach
    void seed() {
        team = data.seedSupportTeam();
        Team other = data.team("Development", 3);
        otherManager = data.manager(other, "Sami", "8", 5);
        data.employee(other, "Yasmine", "10", 2);
        clock.setTo(LocalDate.of(2027, 7, 1));
    }

    private Long submitPaid(AppUser user) {
        return submissions.submit(user.getId(),
                new LeaveRequestCreate("PAID",
                        LocalDate.of(2027, 8, 9), LocalDate.of(2027, 8, 13), false, null))
                .request().id();
    }

    private Long submitSick(AppUser user, String reference) {
        return submissions.submit(user.getId(),
                new LeaveRequestCreate("SICK",
                        LocalDate.of(2027, 7, 15), LocalDate.of(2027, 7, 15), true, reference))
                .request().id();
    }

    private static HttpStatusCode statusOf(Throwable error) {
        assertThat(error).isInstanceOf(ResponseStatusException.class);
        return ((ResponseStatusException) error).getStatusCode();
    }

    @Test
    void employeeCannotReadOrCancelAnotherEmployeesRequest() {
        Long id = submitPaid(team.lea());

        assertThat(statusOf(catchThrowable(() -> readService.get(id, team.paul()))))
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(statusOf(catchThrowable(() -> cancelService.cancel(id, team.paul()))))
                .isEqualTo(HttpStatus.NOT_FOUND);

        assertThat(readService.get(id, team.lea()).id()).isEqualTo(id);
        assertThat(readService.get(id, team.nadia()).id()).isEqualTo(id);
        assertThat(readService.get(id, team.omar()).id()).isEqualTo(id);
        assertThat(cancelService.cancel(id, team.lea()).status())
                .isEqualTo(RequestStatus.CANCELLED);
    }

    @Test
    void managerOfOtherTeamCannotReadApproveOrRejectRequest() {
        Long id = submitPaid(team.lea());

        assertThat(statusOf(catchThrowable(() -> readService.get(id, otherManager))))
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(statusOf(catchThrowable(() -> decisions.approve(otherManager.getId(), id, false))))
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(statusOf(catchThrowable(() -> decisions.reject(otherManager.getId(), id, "no"))))
                .isEqualTo(HttpStatus.NOT_FOUND);

        assertThat(decisions.approve(team.nadia().getId(), id, false).status())
                .isEqualTo(HttpStatus.OK);
    }

    @Test
    void colleagueCalendarMasksConfidentialTypeAndJustification() {
        Long id = submitSick(team.karim(), "SECRET-REF");
        assertThat(decisions.approve(team.nadia().getId(), id, false).status())
                .isEqualTo(HttpStatus.OK);

        LocalDate day = LocalDate.of(2027, 7, 15);
        TeamAbsenceDto colleagueDay = readService.teamAbsences(team.paul(), null, day, day).get(0);
        assertThat(colleagueDay.typeCode()).isEqualTo("ABSENT");
        assertThat(readService.teamAbsences(team.nadia(), null, day, day).get(0).typeCode())
                .isEqualTo("SICK");
        assertThat(readService.teamAbsences(team.omar(), team.team().getId(), day, day).get(0).typeCode())
                .isEqualTo("SICK");

        assertThat(statusOf(catchThrowable(() -> readService.get(id, team.paul()))))
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(readService.get(id, team.nadia()).justificationRef())
                .isEqualTo("SECRET-REF");
        assertThat(readService.get(id, team.omar()).justificationRef())
                .isEqualTo("SECRET-REF");
    }

    private static Throwable catchThrowable(Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            return t;
        }
        throw new AssertionError("Expected a ResponseStatusException");
    }
}
