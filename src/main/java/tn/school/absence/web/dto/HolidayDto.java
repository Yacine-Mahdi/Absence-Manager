package tn.school.absence.web.dto;

import java.time.LocalDate;

public record HolidayDto(
        LocalDate date,
        String label) {
}