package tn.school.absence.web.dto;

import jakarta.validation.constraints.NotNull;

public record UserActiveRequest(
    @NotNull
    Boolean active
) {}
