package tn.school.absence.web.dto;

import java.time.LocalDate;
import tn.school.absence.entity.RequestStatus;

public record TeamAbsenceDto(
        Long requestId,
        Long userId,
        String userFullName,
        LocalDate day,
        String typeCode,
        RequestStatus status) {}
