package tn.school.absence.web.dto;

import java.time.LocalDate;

public record OptimizationItemDto(Long requestId, String employeeName, String typeCode,
        LocalDate startDate, LocalDate endDate, int workingDays, boolean rotation,
        int seniorityYears, int score, boolean granted, boolean fifoGranted) {
}
