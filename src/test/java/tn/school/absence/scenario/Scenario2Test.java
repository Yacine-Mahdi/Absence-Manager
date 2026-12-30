package tn.school.absence.scenario;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.RequestStatus;
import tn.school.absence.service.*;
import tn.school.absence.support.IntegrationTest;
import tn.school.absence.support.TestData;
import tn.school.absence.web.dto.LeaveRequestCreate;
import tn.school.absence.web.dto.LeaveRequestDto;

@IntegrationTest
class Scenario2Test {

    @Autowired
    LeaveRequestService submissions;
    @Autowired
    RequestDecisionService decisions;
    @Autowired
    LeaveRequestCancelService cancellations;
    @Autowired
    TestData data;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    EntityManager em;

    private LeaveRequestDto paid(AppUser user, int from, int to) {
        return submissions.submit(user.getId(), new LeaveRequestCreate("PAID",
                LocalDate.of(2027, 8, from), LocalDate.of(2027, 8, to), false, null)).request();
    }

    private int number(String sql, Long id) {
        em.flush();
        return jdbc.queryForObject(sql, Integer.class, id);
    }

    private int balance(AppUser user) {
        return number("SELECT paid_leave_balance FROM users WHERE id = ?", user.getId());
    }

    private void assertNotifiedOnce(AppUser user, String type) {
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND type = ?",
                Integer.class, user.getId(), type));

        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM email_outbox WHERE to_address = ?",
                Integer.class, user.getEmail()));
    }

    @Test
    void createAndValidate() {
        var team = data.seedSupportTeam();

        // Step 1
        var lea = paid(team.lea(), 9, 13);

        assertEquals(4, lea.workingDays()); // [ ] Lea = 4 days (13th is a holiday)
        assertEquals(RequestStatus.PENDING, lea.status());
        assertNotifiedOnce(team.nadia(), "REQUEST_RECEIVED"); // [ ] Nadia gets a mail on arrival

        // Step 2
        var karim = paid(team.karim(), 6, 10);
        assertEquals(3, karim.workingDays()); // [ ] Karim = 3 days
        var cancelled = cancellations.cancel(karim.id(), team.karim());
        assertEquals(RequestStatus.CANCELLED, cancelled.status());
        assertEquals(20, balance(team.karim())); // [ ] cancelled request deducts nothing

        // Step 3
        assertEquals(HttpStatus.OK,
                decisions.approve(team.nadia().getId(), lea.id(), false).status());
        em.flush();
        assertEquals("APPROVED", jdbc.queryForObject(
                "SELECT status FROM leave_requests WHERE id = ?", String.class, lea.id()));
        assertEquals(6, balance(team.lea())); // [ ] Léa balance 10 -> 6
        assertEquals(4, number(
                "SELECT COUNT(*) FROM absence_days WHERE request_id = ?", lea.id()));
        // [ ] Léa gets a mail on decision
        assertNotifiedOnce(team.lea(), "DECISION_MADE");
    }
}