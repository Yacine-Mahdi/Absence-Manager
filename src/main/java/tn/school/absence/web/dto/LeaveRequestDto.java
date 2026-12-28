package tn.school.absence.web.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.school.absence.entity.LeaveRequest;
import tn.school.absence.entity.RequestStatus;

public record LeaveRequestDto(
        Long id, Long userId, String userFullName, String typeCode,
        LocalDate startDate, LocalDate endDate, int workingDays, RequestStatus status,
        String rejectionRule, String decisionComment,
        String decidedByName, LocalDateTime decidedAt,
        LocalDateTime submittedAt,
        boolean justificationProvided,
        String justificationRef) {

    // Full data: only for the requester. Call it inside a transaction
    public static LeaveRequestDto from(LeaveRequest r) {
        return new LeaveRequestDto(
                r.getId(), r.getUser().getId(), r.getUser().getFullName(), r.getTypeCode(),
                r.getStartDate(), r.getEndDate(), r.getWorkingDays(), r.getStatus(),
                r.getRejectionRule(), r.getDecisionComment(),
                r.getDecidedBy() == null ? null : r.getDecidedBy().getFullName(), r.getDecidedAt(),
                r.getSubmittedAt(), r.isJustificationProvided(), r.getJustificationRef());
    }
}