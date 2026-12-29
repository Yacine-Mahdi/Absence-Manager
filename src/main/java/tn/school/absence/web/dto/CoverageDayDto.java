package tn.school.absence.web.dto;

import java.time.LocalDate;

public record CoverageDayDto(LocalDate date, int present, int required) {}
