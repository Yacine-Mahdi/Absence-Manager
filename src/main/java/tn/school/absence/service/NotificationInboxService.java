package tn.school.absence.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.school.absence.web.dto.NotificationDto;

@Service
public class NotificationInboxService {

    static final int MAX_RESULTS = 50;
    private static final TypeReference<Map<String, Object>> PAYLOAD_TYPE = new TypeReference<>() {};

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final Clock clock;

    public NotificationInboxService(JdbcTemplate jdbc, ObjectMapper mapper, Clock clock) {
        this.jdbc = jdbc;
        this.mapper = mapper;
        this.clock = clock;
    }

    public List<NotificationDto> list(Long userId, boolean unreadOnly) {
        // "? = FALSE OR ..." keeps one fixed SQL string for both cases (no concatenation).
        return jdbc.query("""
                SELECT id, type, payload, created_at, read_at FROM notifications
                WHERE user_id = ? AND (? = FALSE OR read_at IS NULL)
                ORDER BY created_at DESC, id DESC LIMIT ?
                """, (rs, row) -> new NotificationDto(rs.getLong("id"), rs.getString("type"),
                        parse(rs.getString("payload")), toDateTime(rs.getTimestamp("created_at")),
                        toDateTime(rs.getTimestamp("read_at"))),
                userId, unreadOnly, MAX_RESULTS);
    }

    public void markRead(Long userId, Long notificationId) {
        Integer mine = jdbc.queryForObject("SELECT COUNT(*) FROM notifications WHERE id = ? AND user_id = ?",
                Integer.class, notificationId, userId);
        if (mine == null || mine == 0) {
            // Same answer for "does not exist" and "not yours": never leak existence.
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification introuvable");
        }
        jdbc.update("UPDATE notifications SET read_at = ? WHERE id = ? AND read_at IS NULL",
                LocalDateTime.now(clock), notificationId);
    }

    public void markAllRead(Long userId) {
        jdbc.update("UPDATE notifications SET read_at = ? WHERE user_id = ? AND read_at IS NULL",
                LocalDateTime.now(clock), userId);
    }

    private Map<String, Object> parse(String json) {
        try {
            return mapper.readValue(json, PAYLOAD_TYPE);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static LocalDateTime toDateTime(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }
}
