package tn.school.absence.domain.optim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GreedyOptimizerTest {

    private static final long NADIA = 1, LEA = 2, KARIM = 3, SONIA = 4, PAUL = 5;
    private static final List<LocalDate> WEEK_16_AUG = LocalDate.of(2027, 8, 16)
            .datesUntil(LocalDate.of(2027, 8, 21)).toList();

    private static OptimizationCandidate candidate(long userId, int score, int submittedHour) {
        return new OptimizationCandidate(userId * 10, userId, score, WEEK_16_AUG,
                LocalDateTime.of(2027, 7, 1, submittedHour, 0), true);
    }

    // Scenario 5: arrival order Paul, Karim, Léa, Sonia; scores 1, 6, 7, 8.
    private final List<OptimizationCandidate> scenario5 = List.of(
            candidate(PAUL, 1, 9), candidate(KARIM, 6, 10), candidate(LEA, 7, 11), candidate(SONIA, 8, 12));

    @Test
    void priorityScoreIsFiveTimesRotationPlusCappedSeniority() {
        assertEquals(8, PriorityScore.of(true, 3));
        assertEquals(6, PriorityScore.of(false, 6));
        assertEquals(15, PriorityScore.of(true, 12));
        assertEquals(0, PriorityScore.of(false, 0));
    }

    @Test
    void scenario5GreedyGrantsOnlySoniaForAValueOf40() {
        Set<Long> granted = GreedyOptimizer.select(5, 4, Map.of(), scenario5);

        assertEquals(Set.of(SONIA * 10), granted);
        assertEquals(40, GreedyOptimizer.value(scenario5, granted));
    }

    @Test
    void scenario5FifoGrantsOnlyPaulForAValueOf5() {
        Set<Long> granted = FifoBaseline.select(5, 4, Map.of(), scenario5);

        assertEquals(Set.of(PAUL * 10), granted);
        assertEquals(5, GreedyOptimizer.value(scenario5, granted));
    }

    @Test
    void equalScoresAreGrantedInArrivalOrder() {
        var first = candidate(LEA, 7, 9);
        var second = candidate(SONIA, 7, 10);

        assertEquals(Set.of(LEA * 10), GreedyOptimizer.select(5, 4, Map.of(), List.of(second, first)));
    }

    @Test
    void anAlreadyApprovedAbsenceLeavesNoRoomInTheWeek() {
        var approved = Map.of(NADIA, Set.copyOf(WEEK_16_AUG));

        assertEquals(Set.of(), GreedyOptimizer.select(5, 4, approved, scenario5));
    }

    @Test
    void aRequestWithoutEnoughBalanceIsSkippedForTheNextOne() {
        var poorSonia = new OptimizationCandidate(SONIA * 10, SONIA, 8, WEEK_16_AUG,
                LocalDateTime.of(2027, 7, 1, 12, 0), false);
        var candidates = List.of(candidate(LEA, 7, 11), poorSonia);

        assertEquals(Set.of(LEA * 10), GreedyOptimizer.select(5, 4, Map.of(), candidates));
    }

    @Test
    void requestsOnDifferentWeeksAreAllGranted() {
        var nextWeek = new OptimizationCandidate(KARIM * 10, KARIM, 6,
                LocalDate.of(2027, 8, 23).datesUntil(LocalDate.of(2027, 8, 28)).toList(),
                LocalDateTime.of(2027, 7, 1, 10, 0), true);
        var candidates = List.of(candidate(SONIA, 8, 12), nextWeek);

        assertEquals(Set.of(SONIA * 10, KARIM * 10), GreedyOptimizer.select(5, 4, Map.of(), candidates));
    }
}
