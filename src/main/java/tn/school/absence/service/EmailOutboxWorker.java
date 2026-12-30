package tn.school.absence.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Runs outside any request transaction, so a mail failure never breaks a request.
@Component
@ConditionalOnProperty(name = "app.mail.worker.enabled", havingValue = "true", matchIfMissing = true)
public class EmailOutboxWorker {

    static final int MAX_ATTEMPTS = 5;
    static final int BATCH_SIZE = 20;
    private static final int MAX_ERROR_LENGTH = 300;
    private static final Logger log = LoggerFactory.getLogger(EmailOutboxWorker.class);

    private record OutboxMail(long id, String to, String subject, String body, int attempts) {}

    private final JdbcTemplate jdbc;
    private final JavaMailSender mailSender;
    private final Clock clock;
    private final String from;

    public EmailOutboxWorker(JdbcTemplate jdbc, JavaMailSender mailSender, Clock clock,
                             @Value("${app.mail.from}") String from) {
        this.jdbc = jdbc;
        this.mailSender = mailSender;
        this.clock = clock;
        this.from = from;
    }

    @Scheduled(fixedDelay = 5000)
    public void sendPending() {
        List<OutboxMail> mails = jdbc.query("""
                SELECT id, to_address, subject, body, attempts FROM email_outbox
                WHERE status = 'PENDING' ORDER BY created_at, id LIMIT ?
                """, (rs, row) -> new OutboxMail(rs.getLong("id"), rs.getString("to_address"),
                        rs.getString("subject"), rs.getString("body"), rs.getInt("attempts")),
                BATCH_SIZE);
        mails.forEach(this::send);
    }

    private void send(OutboxMail mail) {
        int attempts = mail.attempts() + 1;
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(mail.to());
            message.setSubject(mail.subject());
            message.setText(mail.body());
            mailSender.send(message);
        } catch (RuntimeException e) {
            // One bad mail must not stop the others; it is retried on the next run.
            String status = attempts >= MAX_ATTEMPTS ? "FAILED" : "PENDING";
            jdbc.update("UPDATE email_outbox SET status = ?, attempts = ?, last_error = ? WHERE id = ?",
                    status, attempts, shorten(e.getMessage()), mail.id());
            log.warn("Outbox mail {} not sent (attempt {}/{}): {}", mail.id(), attempts, MAX_ATTEMPTS,
                    e.getClass().getSimpleName());
            return;
        }
        // Outside the try: if this update fails, the mail must not be counted as a failed send.
        jdbc.update("UPDATE email_outbox SET status = 'SENT', attempts = ?, sent_at = ? WHERE id = ?",
                attempts, LocalDateTime.now(clock), mail.id());
    }

    private static String shorten(String error) {
        if (error == null) return null;
        return error.length() <= MAX_ERROR_LENGTH ? error : error.substring(0, MAX_ERROR_LENGTH);
    }
}
