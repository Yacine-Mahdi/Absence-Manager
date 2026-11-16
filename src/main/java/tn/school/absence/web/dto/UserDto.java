
package tn.school.absence.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import tn.school.absence.entity.Role;

public record UserDto(
    Long id,
    String email,
    String fullName,
    Role role,
    Long teamId,
    LocalDate hireDate,
    BigDecimal paidLeaveBalance,
    boolean active,
    int seniorityYears
) {}
