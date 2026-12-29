package tn.school.absence.web.dto;

public record LeaveTypeDto(String code, boolean deductsBalance, boolean requiresJustification,
        int noticeDays, Integer maxConsecutiveWorkingDays, boolean confidential) {
}