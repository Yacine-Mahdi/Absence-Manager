package tn.school.absence.domain.rule;

import java.time.LocalDate;
import java.util.Objects;

/** A date range with inclusive start and end dates. */
public record DateRange(LocalDate start, LocalDate end) {

    public DateRange {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("end before start");
        }
    }

    public boolean overlaps(DateRange other) {
        return !end.isBefore(other.start()) && !start.isAfter(other.end());
    }
}
