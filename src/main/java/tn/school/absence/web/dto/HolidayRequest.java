package tn.school.absence.web.dto;

import java.time.LocalDate;

public record HolidayRequest(
        LocalDate date,
        String label) {
}