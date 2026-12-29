package tn.school.absence.domain.calc;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Forecasts coverage on working days supplied by the caller.
 * In Scenario 3, a team of five with a minimum of four would have three present on
 * 28–30 July 2027 if Sonia joins Karim on leave, and four present on 2 August.
 */
public final class CoverageCalculator {

    /**
     * The team size includes the manager and the requester. The map contains only
     * approved absences for team members, keyed by user ID.
     */
    public List<CoverageDay> check(int teamSize, int minStaff,
                                   Map<Long, Set<LocalDate>> approvedAbsencesByUserId,
                                   long requesterId, List<LocalDate> requestedWorkingDays) {
        List<CoverageDay> coverage = new ArrayList<>();
        for (LocalDate date : requestedWorkingDays) {
            int present = teamSize - 1; // Count the requester once, even if already absent.
            for (var absence : approvedAbsencesByUserId.entrySet()) {
                if (absence.getKey() != requesterId && absence.getValue().contains(date)) {
                    present--;
                }
            }
            coverage.add(new CoverageDay(date, present, minStaff, present < minStaff));
        }
        return List.copyOf(coverage);
    }

    public static List<CoverageDay> belowMinimum(List<CoverageDay> coverage) {
        return coverage.stream().filter(CoverageDay::below).toList();
    }
}
