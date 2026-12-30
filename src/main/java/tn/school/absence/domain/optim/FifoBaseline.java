package tn.school.absence.domain.optim;

import java.time.LocalDate;
import java.util.*;

public final class FifoBaseline {
    private FifoBaseline() {
    }

    public static Set<Long> select(int teamSize, int minStaff,
            Map<Long, Set<LocalDate>> approvedAbsencesByUserId, List<OptimizationCandidate> candidates) {
        List<OptimizationCandidate> byArrival = candidates.stream()
                .sorted(Comparator.comparing(OptimizationCandidate::submittedAt))
                .toList();
        return GreedyOptimizer.grantInOrder(teamSize, minStaff, approvedAbsencesByUserId, byArrival);
    }
}
