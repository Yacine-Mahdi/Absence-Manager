package tn.school.absence.web.dto;

import java.util.List;

// 409, rule = "MIN_COVERAGE"
public record CoverageAlertError(String rule, String message, List<CoverageDayDto> days) {
}