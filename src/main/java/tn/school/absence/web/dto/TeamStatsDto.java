package tn.school.absence.web.dto;

import java.util.List;

public record TeamStatsDto(Long teamId, String teamName, String month, int teamSize, int workingDays,
        int absentDays, double absenceRate, int conflicts, List<TypeDaysDto> byType,
        List<EmployeeStatsDto> employees) {
}
