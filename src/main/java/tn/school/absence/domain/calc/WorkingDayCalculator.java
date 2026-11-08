package tn.school.absence.domain.calc;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;

/**
 * Counts working days: Monday to Friday, excluding holidays entered by HR.
 * Plain Java on purpose: no Spring, no JPA. Unit-test it directly.
 */
public final class WorkingDayCalculator {

    private final Set<LocalDate> holidays;

    public WorkingDayCalculator(Set<LocalDate> holidays) {
        this.holidays = Set.copyOf(holidays);
    }

    public boolean isWorkingDay(LocalDate d) {
        DayOfWeek w = d.getDayOfWeek();
        boolean weekend = w == DayOfWeek.SATURDAY || w == DayOfWeek.SUNDAY;
        return !weekend && !holidays.contains(d);
    }

    /** Number of working days from start to end, both included. */
    public int count(LocalDate start, LocalDate end) {
        if (end.isBefore(start)) throw new IllegalArgumentException("end before start");
        int n = 0;
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            if (isWorkingDay(d)) n++;
        }
        return n;
    }
}
