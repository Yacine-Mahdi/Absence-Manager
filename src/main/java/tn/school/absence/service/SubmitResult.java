package tn.school.absence.service;

import tn.school.absence.web.dto.LeaveRequestDto;
import tn.school.absence.web.dto.RuleViolationError;

public record SubmitResult(LeaveRequestDto request, RuleViolationError error) {
}