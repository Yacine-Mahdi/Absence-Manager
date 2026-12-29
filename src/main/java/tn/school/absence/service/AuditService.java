package tn.school.absence.service;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private final JdbcTemplate jdbc;
    private final Clock clock;

    public AuditService(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    public void recordCancel(Long actorId, Long requestId, Long targetUserId) {
        jdbc.update("""
                INSERT INTO audit_logs
                    (actor_id, action, entity_type, entity_id, target_user_id, details, created_at)
                VALUES (?, 'CANCEL', 'LEAVE_REQUEST', ?, ?, ?, ?)
                """, actorId, requestId, targetUserId, "{}", LocalDateTime.now(clock));
    }
}
