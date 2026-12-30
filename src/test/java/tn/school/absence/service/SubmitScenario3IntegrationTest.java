package tn.school.absence.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import tn.school.absence.support.IntegrationTest;
import tn.school.absence.support.TestData;
import tn.school.absence.web.dto.LeaveRequestCreate;

@IntegrationTest
class SubmitScenario3IntegrationTest {

    @Autowired
    LeaveRequestService service;
    @Autowired
    TestData data;
    @Autowired
    JdbcTemplate jdbc;

    private LeaveRequestCreate paid(int fromDay, int toDay) {
        return new LeaveRequestCreate("PAID", LocalDate.of(2027, 8, fromDay),
                LocalDate.of(2027, 8, toDay), false, null);
    }

    private void assertRejected(SubmitResult result, String rule) {
        assertEquals(rule, result.error().rule());
        Long id = result.error().requestId();
        assertEquals("REJECTED", jdbc.queryForObject(
                "SELECT status FROM leave_requests WHERE id = ?", String.class, id));
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM conflict_log WHERE request_id = ? AND rule_code = ?",
                Integer.class, id, rule));
    }

    @Test
    void paulHasNotEnoughBalance() {
        var team = data.seedSupportTeam();

        assertRejected(service.submit(team.paul().getId(), paid(9, 20)), "INSUFFICIENT_BALANCE");
    }

    @Test
    void leaCannotOverlapHerPendingRequest() {
        var team = data.seedSupportTeam();
        service.submit(team.lea().getId(), paid(9, 13));

        assertRejected(service.submit(team.lea().getId(), paid(12, 16)), "OVERLAP");
    }
}