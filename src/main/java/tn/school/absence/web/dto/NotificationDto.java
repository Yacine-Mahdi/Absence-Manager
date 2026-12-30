package tn.school.absence.web.dto;

import java.time.LocalDateTime;
import java.util.Map;

public record NotificationDto(Long id, String type, Map<String, Object> payload,
                              LocalDateTime createdAt, LocalDateTime readAt) {
}
