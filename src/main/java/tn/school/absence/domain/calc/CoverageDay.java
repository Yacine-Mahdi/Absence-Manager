package tn.school.absence.domain.calc;

import java.time.LocalDate;

public record CoverageDay(LocalDate date, int present, int required, boolean below) {
}
