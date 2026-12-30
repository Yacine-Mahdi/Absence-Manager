package tn.school.absence.service;

import java.util.Objects;

import org.springframework.stereotype.Component;

import tn.school.absence.entity.AbsenceDay;
import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.LeaveType;
import tn.school.absence.entity.RequestStatus;
import tn.school.absence.entity.Role;
import tn.school.absence.web.dto.TeamAbsenceDto;

@Component
public class TeamAbsenceMapper {

    public static final String ABSENT_CODE = "ABSENT";

    public TeamAbsenceDto toDto(
            AbsenceDay absence,
            LeaveType type,
            AppUser viewer,
            AppUser absentUser
    ) {
        boolean canSeeType = viewer.getRole() == Role.HR
                || Objects.equals(viewer.getId(), absentUser.getId())
                || (viewer.getRole() == Role.MANAGER
                && viewer.getTeamId() != null
                && Objects.equals(viewer.getTeamId(), absentUser.getTeamId()));

        String typeCode = type != null && type.isConfidential() && !canSeeType
                ? ABSENT_CODE
                : absence.getTypeCode();

        return new TeamAbsenceDto(
                absence.getId().requestId(),
                absence.getUserId(),
                absentUser.getFullName(),
                absence.getId().day(),
                typeCode,
                RequestStatus.APPROVED
        );
    }
}
