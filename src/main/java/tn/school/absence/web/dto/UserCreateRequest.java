
package tn.school.absence.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import tn.school.absence.entity.Role;

public record UserCreateRequest(
    @NotBlank @Email @Size(max = 150)
    String email,

    @NotBlank @Size(max = 120)
    String fullName,

    @NotBlank @Size(min = 8, max = 100)
    String password,

    @NotNull
    Role role,

    Long teamId,

    @NotNull
    LocalDate hireDate,

    @NotNull @PositiveOrZero @Digits(integer = 4, fraction = 1)
    BigDecimal paidLeaveBalance
) {}
