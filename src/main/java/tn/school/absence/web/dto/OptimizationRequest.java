package tn.school.absence.web.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record OptimizationRequest(Long teamId, @NotNull LocalDate windowStart, @NotNull LocalDate windowEnd) {
}
