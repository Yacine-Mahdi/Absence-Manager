package tn.school.absence.domain.rule;

import java.time.LocalDate;
import java.util.Objects;

import tn.school.absence.domain.model.LeaveTypePolicy;

public record RequestContext(
        LeaveTypePolicy type,
        LocalDate start,        // inclus
        LocalDate end,          // inclus
        int workingDays,        // calculé côté serveur (week-ends et fériés exclus)
        LocalDate today) {      //fourni par l'appelant

    public RequestContext {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        Objects.requireNonNull(today, "today");
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("end before start");
        }
        if (workingDays < 0) {
            throw new IllegalArgumentException("workingDays < 0");
        }
    }
}
