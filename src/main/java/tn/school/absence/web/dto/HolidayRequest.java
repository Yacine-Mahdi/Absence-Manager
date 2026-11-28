package tn.school.absence.web.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record HolidayRequest(
    @NotNull(message = "Date cannot be null")
    LocalDate date,

    @NotBlank(message = "Label cannot be blank")
    @Size(max = 100, message = "Label cannot exceed 100 characters")
    String label
) {}