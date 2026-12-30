package tn.school.absence.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import tn.school.absence.entity.AppUser;
import tn.school.absence.support.IntegrationTest;
import tn.school.absence.support.TestData;
import tn.school.absence.web.dto.LeaveRequestCreate;

@IntegrationTest
class NotificationIntegrationTest {

    @Autowired LeaveRequestService submissions;
    @Autowired RequestDecisionService decisions;
    @Autowired LeaveRequestCancelService cancellations;
    @Autowired TestData data;
    @Autowired JdbcTemplate jdbc;

    @Test
    void submittingCreatesOneNotificationAndOneMailForTheTeamManager() {
        var team = data.seedSupportTeam();

        submitPaid(team.lea(), LocalDate.of(2027, 8, 9), LocalDate.of(2027, 8, 13));

        assertEquals(List.of("REQUEST_RECEIVED"), notificationTypes(team.nadia()));
        assertEquals(1, count("SELECT COUNT(*) FROM notifications"));
        assertEquals(1, count("SELECT COUNT(*) FROM email_outbox WHERE to_address = ? AND status = 'PENDING'",
                team.nadia().getEmail()));
        assertEquals(1, count("SELECT COUNT(*) FROM email_outbox"));
    }

    @Test
    void aManagersRequestIsAnnouncedToHr() {
        var team = data.seedSupportTeam();

        submitPaid(team.nadia(), LocalDate.of(2027, 9, 20), LocalDate.of(2027, 9, 21));

        assertEquals(List.of("REQUEST_RECEIVED"), notificationTypes(team.omar()));
        assertEquals(List.of(), notificationTypes(team.nadia()));
    }

    @Test
    void refusedAtEntryNotifiesNobody() {
        var team = data.seedSupportTeam();

        // Paul has 5 days and asks for 9: INSUFFICIENT_BALANCE at entry.
        var result = submissions.submit(team.paul().getId(), new LeaveRequestCreate(
                "PAID", LocalDate.of(2027, 8, 9), LocalDate.of(2027, 8, 20), false, null));

        assertNotNull(result.error());
        assertEquals(0, count("SELECT COUNT(*) FROM notifications"));
        assertEquals(0, count("SELECT COUNT(*) FROM email_outbox"));
    }

    @Test
    void justificationReferenceNeverLeavesTheRequest() {
        var team = data.seedSupportTeam();
        Long id = submissions.submit(team.karim().getId(), new LeaveRequestCreate(
                "SICK", LocalDate.of(2027, 6, 2), LocalDate.of(2027, 6, 3), true, "CERT-SECRET-42"))
                .request().id();
        decisions.approve(team.nadia().getId(), id, true);

        assertEquals(0, count("SELECT COUNT(*) FROM notifications WHERE payload LIKE ?", "%CERT-SECRET-42%"));
        assertEquals(0, count("SELECT COUNT(*) FROM email_outbox WHERE subject LIKE ? OR body LIKE ?",
                "%CERT-SECRET-42%", "%CERT-SECRET-42%"));
        assertEquals(2, count("SELECT COUNT(*) FROM email_outbox"));
    }

    @Test
    void decisionsAreSentToTheRequester() {
        var team = data.seedSupportTeam();
        Long approved = submitPaid(team.lea(), LocalDate.of(2027, 8, 9), LocalDate.of(2027, 8, 13));
        Long rejected = submitPaid(team.sonia(), LocalDate.of(2027, 9, 6), LocalDate.of(2027, 9, 7));

        decisions.approve(team.nadia().getId(), approved, false);
        decisions.reject(team.nadia().getId(), rejected, "Période chargée");

        assertEquals(List.of("DECISION_MADE"), notificationTypes(team.lea()));
        assertEquals("APPROVED", payloadField(team.lea(), "status"));
        assertEquals(List.of("DECISION_MADE"), notificationTypes(team.sonia()));
        assertEquals("Période chargée", payloadField(team.sonia(), "comment"));
        assertEquals(1, count("SELECT COUNT(*) FROM email_outbox WHERE to_address = ? AND body LIKE ?",
                team.sonia().getEmail(), "%Période chargée%"));
    }

    @Test
    void cancelByTheRequesterNotifiesTheManagerOnly() {
        var team = data.seedSupportTeam();
        Long id = submitPaid(team.lea(), LocalDate.of(2027, 8, 9), LocalDate.of(2027, 8, 13));

        cancellations.cancel(id, team.lea());

        assertEquals(List.of("REQUEST_CANCELLED", "REQUEST_RECEIVED"), notificationTypes(team.nadia()));
        assertEquals(List.of(), notificationTypes(team.lea()));
    }

    @Test
    void cancelByHrAlsoNotifiesTheRequester() {
        var team = data.seedSupportTeam();
        Long id = submitPaid(team.lea(), LocalDate.of(2027, 8, 9), LocalDate.of(2027, 8, 13));

        cancellations.cancel(id, team.omar());

        assertEquals(List.of("REQUEST_CANCELLED"), notificationTypes(team.lea()));
        assertEquals(List.of("REQUEST_CANCELLED", "REQUEST_RECEIVED"), notificationTypes(team.nadia()));
        assertEquals(List.of(), notificationTypes(team.omar()));
    }

    @Test
    void notificationPayloadMatchesTheContract() {
        var team = data.seedSupportTeam();
        Long id = submitPaid(team.lea(), LocalDate.of(2027, 8, 9), LocalDate.of(2027, 8, 13));

        assertEquals(id.toString(), payloadField(team.nadia(), "requestId"));
        assertEquals("Léa", payloadField(team.nadia(), "employeeName"));
        assertEquals("PAID", payloadField(team.nadia(), "typeCode"));
        assertEquals("2027-08-09", payloadField(team.nadia(), "startDate"));
        assertEquals("2027-08-13", payloadField(team.nadia(), "endDate"));
        assertNull(payloadField(team.nadia(), "status"));
        assertFalse(jdbc.queryForObject("SELECT body FROM email_outbox", String.class).isBlank());
    }

    private Long submitPaid(AppUser user, LocalDate start, LocalDate end) {
        return submissions.submit(user.getId(), new LeaveRequestCreate("PAID", start, end, false, null))
                .request().id();
    }

    private List<String> notificationTypes(AppUser user) {
        return jdbc.queryForList("SELECT type FROM notifications WHERE user_id = ? ORDER BY type",
                String.class, user.getId());
    }

    private String payloadField(AppUser user, String field) {
        return jdbc.queryForObject("""
                SELECT JSON_UNQUOTE(JSON_EXTRACT(payload, CONCAT('$.', ?))) FROM notifications
                WHERE user_id = ? ORDER BY id DESC LIMIT 1
                """, String.class, field, user.getId());
    }

    private int count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Integer.class, args);
    }
}
