package tn.school.absence.domain.optim;

import java.time.LocalDate;
import java.util.*;
import tn.school.absence.domain.calc.CoverageCalculator;

public final class GreedyOptimizer {
    private GreedyOptimizer() {
    }

    public static Set<Long> select(int teamSize, int minStaff,
            Map<Long, Set<LocalDate>> approvedAbsencesByUserId, List<OptimizationCandidate> candidates) {
        List<OptimizationCandidate> byPriority = candidates.stream()
                .sorted(Comparator.comparingInt(OptimizationCandidate::score).reversed()
                        .thenComparing(OptimizationCandidate::submittedAt))
                .toList();
        return grantInOrder(teamSize, minStaff, approvedAbsencesByUserId, byPriority);
    }

    public static int value(List<OptimizationCandidate> candidates, Set<Long> granted) {
        return candidates.stream().filter(c -> granted.contains(c.requestId()))
                .mapToInt(OptimizationCandidate::value).sum();
    }

    // Each grant becomes an absence for the next checks, so the minimum holds for the whole plan.
    static Set<Long> grantInOrder(int teamSize, int minStaff,
            Map<Long, Set<LocalDate>> approvedAbsencesByUserId, List<OptimizationCandidate> order) {
        Map<Long, Set<LocalDate>> absences = new HashMap<>();
        approvedAbsencesByUserId.forEach((user, days) -> absences.put(user, new HashSet<>(days)));
        var coverage = new CoverageCalculator();
        Set<Long> granted = new LinkedHashSet<>();
        for (OptimizationCandidate c : order) {
            if (!c.balanceOk()) {
                continue;
            }
            var below = CoverageCalculator.belowMinimum(
                    coverage.check(teamSize, minStaff, absences, c.userId(), c.workingDays()));
            if (below.isEmpty()) {
                granted.add(c.requestId());
                absences.computeIfAbsent(c.userId(), u -> new HashSet<>()).addAll(c.workingDays());
            }
        }
        return granted;
    }
}
