package tn.school.absence.domain.rule;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import tn.school.absence.domain.calc.CoverageDay;
import tn.school.absence.domain.model.LeaveTypePolicy;

public record RequestContext(
        LeaveTypePolicy type,
        LocalDate start,
        LocalDate end,
        int workingDays,
        LocalDate today,
        long requesterId,
        BigDecimal balance,
        boolean justificationProvided,
        String justificationRef,
        List<DateRange> activeRequests,
        List<CoverageDay> coverage) {

    public RequestContext {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        Objects.requireNonNull(today, "today");
        Objects.requireNonNull(balance, "balance");
        activeRequests = List.copyOf(activeRequests);
        coverage = List.copyOf(coverage);
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("end before start");
        }
        if (workingDays < 0) {
            throw new IllegalArgumentException("workingDays < 0");
        }
    }

    /** Submission does not compute a coverage forecast. */
    public RequestContext(LeaveTypePolicy type, LocalDate start, LocalDate end, int workingDays,
                          LocalDate today, long requesterId, BigDecimal balance,
                          boolean justificationProvided, String justificationRef,
                          List<DateRange> activeRequests) {
        this(type, start, end, workingDays, today, requesterId, balance, justificationProvided,
            justificationRef, activeRequests, List.of());
    }
}
