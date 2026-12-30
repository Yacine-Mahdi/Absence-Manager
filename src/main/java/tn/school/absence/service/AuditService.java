package tn.school.absence.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final Clock clock;

    public AuditService(JdbcTemplate jdbc, ObjectMapper mapper, Clock clock) {
        this.jdbc = jdbc;
        this.mapper = mapper;
        this.clock = clock;
    }

    public void record(Long actorId, String action, String entityType, Long entityId,
            Long targetUserId, Map<String, Object> details) {
        try {
            jdbc.update("""
                    INSERT INTO audit_logs
                      (actor_id, action, entity_type, entity_id, target_user_id, details, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, actorId, action, entityType, entityId, targetUserId,
                    mapper.writeValueAsString(details), LocalDateTime.now(clock));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    public void recordCancel(Long actorId, Long requestId, Long targetUserId) {
        record(actorId, "CANCEL", "LEAVE_REQUEST", requestId, targetUserId, Map.of());
    }
}