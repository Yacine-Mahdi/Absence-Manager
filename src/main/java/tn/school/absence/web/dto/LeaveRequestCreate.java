package tn.school.absence.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record LeaveRequestCreate(
        @NotBlank String typeCode, @NotNull LocalDate startDate, @NotNull LocalDate endDate,
        boolean justificationProvided, @Size(max = 200) String justificationRef) {
}