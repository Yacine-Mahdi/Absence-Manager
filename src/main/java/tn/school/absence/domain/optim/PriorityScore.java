package tn.school.absence.domain.optim;

public final class PriorityScore {
    private PriorityScore() {
    }

    // rotation = no approved leave in the same month last year
    public static int of(boolean rotation, int seniorityYears) {
        return 5 * (rotation ? 1 : 0) + Math.min(Math.max(seniorityYears, 0), 10);
    }
}
