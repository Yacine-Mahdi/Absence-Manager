package tn.school.absence.web.dto;

import java.math.BigDecimal;

public record EmployeeStatsDto(Long userId, String fullName, int absentDays, int paidDays,
        BigDecimal paidLeaveBalance) {
}
