package tn.school.absence.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import tn.school.absence.support.IntegrationTest;

// The worker bean is off in tests (app.mail.worker.enabled=false), so each test builds its own.
@IntegrationTest
class EmailOutboxWorkerTest {

    @Autowired JdbcTemplate jdbc;
    @Autowired Clock clock;

    private JavaMailSender mailSender;
    private EmailOutboxWorker worker;

    @BeforeEach
    void setUp() {
        mailSender = mock(JavaMailSender.class);
        worker = new EmailOutboxWorker(jdbc, mailSender, clock, "no-reply@test.local");
    }

    @Test
    void sentMailBecomesSent() {
        long id = pendingMail("lea@company.tn");

        worker.sendPending();

        verify(mailSender).send(argThat((SimpleMailMessage m) ->
                "lea@company.tn".equals(m.getTo()[0]) && "Sujet".equals(m.getSubject())));
        Map<String, Object> row = row(id);
        assertEquals("SENT", row.get("status"));
        assertEquals(1, row.get("attempts"));
        assertNotNull(row.get("sent_at"));
    }

    @Test
    void failedMailStaysPendingWithTheError() {
        long id = pendingMail("lea@company.tn");
        doThrow(new MailSendException("Connection refused")).when(mailSender).send(any(SimpleMailMessage.class));

        worker.sendPending();

        Map<String, Object> row = row(id);
        assertEquals("PENDING", row.get("status"));
        assertEquals(1, row.get("attempts"));
        assertEquals("Connection refused", row.get("last_error"));
    }

    @Test
    void givesUpAfterFiveAttempts() {
        long id = pendingMail("lea@company.tn");
        doThrow(new MailSendException("Connection refused")).when(mailSender).send(any(SimpleMailMessage.class));

        for (int run = 0; run < EmailOutboxWorker.MAX_ATTEMPTS + 2; run++) {
            worker.sendPending();
        }

        verify(mailSender, times(EmailOutboxWorker.MAX_ATTEMPTS)).send(any(SimpleMailMessage.class));
        Map<String, Object> row = row(id);
        assertEquals("FAILED", row.get("status"));
        assertEquals(EmailOutboxWorker.MAX_ATTEMPTS, row.get("attempts"));
    }

    @Test
    void oneBadMailDoesNotBlockTheOthers() {
        long bad = pendingMail("broken@company.tn");
        long good = pendingMail("nadia@company.tn");
        doThrow(new MailSendException("Invalid address")).when(mailSender)
                .send(argThat((SimpleMailMessage m) -> "broken@company.tn".equals(m.getTo()[0])));

        worker.sendPending();

        assertEquals("PENDING", row(bad).get("status"));
        assertEquals("SENT", row(good).get("status"));
    }

    private long pendingMail(String to) {
        jdbc.update("""
                INSERT INTO email_outbox (to_address, subject, body, status, attempts, created_at)
                VALUES (?, 'Sujet', 'Corps', 'PENDING', 0, ?)
                """, to, LocalDateTime.now(clock));
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private Map<String, Object> row(long id) {
        return jdbc.queryForMap("SELECT status, attempts, last_error, sent_at FROM email_outbox WHERE id = ?", id);
    }
}
