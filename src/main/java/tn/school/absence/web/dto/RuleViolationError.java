package tn.school.absence.web.dto;

import java.util.List;

public record RuleViolationError(String rule, String message, Long requestId,
        List<ViolationDto> violations) {
}