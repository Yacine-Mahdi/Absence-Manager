package tn.school.absence.domain.optim;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record OptimizationCandidate(long requestId, long userId, int score,
        List<LocalDate> workingDays, LocalDateTime submittedAt, boolean balanceOk) {

    public OptimizationCandidate {
        workingDays = List.copyOf(workingDays);
    }

    public int value() {
        return score * workingDays.size();
    }
}
