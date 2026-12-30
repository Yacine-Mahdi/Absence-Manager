package tn.school.absence.web.dto;

import java.util.List;

public record InboxItemDto(LeaveRequestDto request, List<CoverageDayDto> coverageAlerts) {}
