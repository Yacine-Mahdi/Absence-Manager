package tn.school.absence.web.dto;

import java.math.BigDecimal;

public record MeDto(Long id, String email, String fullName, String role, Long teamId, BigDecimal paidLeaveBalance) {}
