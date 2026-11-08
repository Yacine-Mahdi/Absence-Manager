package tn.school.absence.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record TeamRequest(@NotBlank String name, @Min(0) int minStaff) {}
