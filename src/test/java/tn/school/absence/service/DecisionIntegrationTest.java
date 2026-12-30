package tn.school.absence.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import tn.school.absence.entity.AppUser;
import tn.school.absence.support.IntegrationTest;
import tn.school.absence.support.TestData;
import tn.school.absence.web.dto.LeaveRequestCreate;

@IntegrationTest
class DecisionIntegrationTest {

    @Autowired
    LeaveRequestService submissions;
    @Autowired
    RequestDecisionService decisions;
    @Autowired
    TestData data;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    EntityManager em;

    private Long submit(AppUser user, LocalDate start, LocalDate end) {
        return submissions.submit(user.getId(),
                new LeaveRequestCreate("PAID", start, end, false, null)).request().id();
    }

    private static LocalDate day(int month, int day) {
        return LocalDate.of(2027, month, day);
    }

    private int count(String sql, Object arg) {
        em.flush();
        return jdbc.queryForObject(sql, Integer.class, arg);
    }

    @Test
    void approvingLeaDeductsFourDaysOnce() {
        var team = data.seedSupportTeam();
        Long id = submit(team.lea(), day(8, 9), day(8, 13));

        assertEquals(HttpStatus.OK, decisions.approve(team.nadia().getId(), id, false).status());
        assertEquals(HttpStatus.CONFLICT,
                decisions.approve(team.nadia().getId(), id, false).status());

        assertEquals(4, count("SELECT COUNT(*) FROM absence_days WHERE request_id = ?", id));
        assertEquals(6, count("SELECT paid_leave_balance FROM users WHERE id = ?",
                team.lea().getId()));
    }

    @Test
    void managerCannotApproveHerself() {
        var team = data.seedSupportTeam();
        Long id = submit(team.nadia(), day(9, 20), day(9, 21));

        assertEquals(HttpStatus.FORBIDDEN,
                decisions.approve(team.nadia().getId(), id, false).status());
        assertEquals(HttpStatus.OK, decisions.approve(team.omar().getId(), id, false).status());
    }

    @Test
    void coverageAlertNeedsConfirmation() {
        var team = data.seedSupportTeam();
        Long karim = submit(team.karim(), day(7, 26), day(7, 30));
        assertEquals(HttpStatus.OK,
                decisions.approve(team.nadia().getId(), karim, false).status());
        Long sonia = submit(team.sonia(), day(7, 28), day(8, 2));

        assertEquals(HttpStatus.CONFLICT,
                decisions.approve(team.nadia().getId(), sonia, false).status());
        assertEquals(HttpStatus.OK,
                decisions.approve(team.nadia().getId(), sonia, true).status());
        assertEquals(1, count("SELECT COUNT(*) FROM leave_requests "
                + "WHERE id = ? AND coverage_override_by IS NOT NULL", sonia));
    }

    @Test
    void rejectionKeepsBalance() {
        var team = data.seedSupportTeam();
        Long id = submit(team.lea(), day(8, 9), day(8, 13));

        assertEquals(HttpStatus.OK,
                decisions.reject(team.nadia().getId(), id, "Période chargée").status());

        assertEquals(0, count("SELECT COUNT(*) FROM absence_days WHERE request_id = ?", id));
        assertEquals(10, count("SELECT paid_leave_balance FROM users WHERE id = ?",
                team.lea().getId()));
    }

    @Test
    void nonPaidTypesKeepBalance() {
        var team = data.seedSupportTeam();
        String[] types = { "SICK", "BIRTH", "BEREAVEMENT", "UNPAID" };
        for (int i = 0; i < types.length; i++) {
            LocalDate monday = day(6, 7).plusWeeks(i);
            Long id = submissions.submit(team.lea().getId(),
                    new LeaveRequestCreate(types[i], monday, monday, true, "ref"))
                    .request().id();
            assertEquals(HttpStatus.OK,
                    decisions.approve(team.nadia().getId(), id, false).status());
        }
        assertEquals(10, count("SELECT paid_leave_balance FROM users WHERE id = ?",
                team.lea().getId()));
    }
}