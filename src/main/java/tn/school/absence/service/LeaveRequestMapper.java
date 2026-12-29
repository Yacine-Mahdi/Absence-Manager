package tn.school.absence.service;

import java.util.Objects;

import org.springframework.stereotype.Component;

import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.LeaveRequest;
import tn.school.absence.entity.Role;
import tn.school.absence.web.dto.LeaveRequestDto;

@Component
public class LeaveRequestMapper {

    public LeaveRequestDto toDto(
            LeaveRequest request,
            AppUser viewer,
            AppUser requester,
            String decidedByName
    ) {
        String justificationRef = canSeeJustificationRef(request, viewer, requester)
                ? request.getJustificationRef()
                : null;

        return new LeaveRequestDto(
                request.getId(),
                requester.getId(),
                requester.getFullName(),
                request.getTypeCode(),
                request.getStartDate(),
                request.getEndDate(),
                request.getWorkingDays(),
                request.getStatus(),
                request.getRejectionRule(),
                request.getDecisionComment(),
                decidedByName,
                request.getDecidedAt(),
                request.getSubmittedAt(),
                request.isJustificationProvided(),
                justificationRef
        );
    }

    private boolean canSeeJustificationRef(LeaveRequest request, AppUser viewer, AppUser requester) {
        if (viewer.getRole() == Role.HR) {
            return true;
        }
        if (Objects.equals(viewer.getEmail(), requester.getEmail())) {
            return true;
        }
        return viewer.getRole() == Role.MANAGER
                && viewer.getTeamId() != null
                && Objects.equals(viewer.getTeamId(), requester.getTeamId());
    }
}
