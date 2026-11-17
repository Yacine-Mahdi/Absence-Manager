package tn.school.absence.domain;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import tn.school.absence.domain.calc.CoverageCalculator;
import tn.school.absence.domain.calc.WorkingDayCalculator;

public class Scenario3Test {
    private final WorkingDayCalculator calc = new WorkingDayCalculator(
        Set.of(LocalDate.of(2027, 7, 25), LocalDate.of(2027, 8, 13)));
    private final CoverageCalculator coverageCalc=new CoverageCalculator(calc);
    private static LocalDate d(int month, int day) { return LocalDate.of(2027, month, day); }
    private List<LocalDate> allDays(LocalDate start, LocalDate end) {
        return start.datesUntil(end.plusDays(1)).toList();
    }

    @Test
    void scenario3_soniaBreaksTheMinimumOn28_29_30July_butNotOn2August() {

        Map<String, Set<LocalDate>> approved = new HashMap<>();

        for (LocalDate day : allDays(d(7, 26), d(7, 30)))
        {
            if (!approved.containsKey("KARIM"))
            {
                approved.put("KARIM", new HashSet<>());
            }
            approved.get("KARIM").add(day);
        }

        var shortfalls = coverageCalc.daysBelowMinimum(5, 4, approved, allDays(d(7, 28), d(8, 2)));

        assertEquals(List.of(d(7, 28), d(7, 29), d(7, 30)), shortfalls);
    }

}
