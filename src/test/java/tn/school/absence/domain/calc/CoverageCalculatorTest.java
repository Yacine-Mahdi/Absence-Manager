package tn.school.absence.domain.calc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

class CoverageCalculatorTest {

    private static final long KARIM_ID = 32L;
    private static final long SONIA_ID = 33L;
    private static final LocalDate JULY_28 = LocalDate.of(2027, 7, 28);
    private static final LocalDate JULY_29 = JULY_28.plusDays(1);
    private static final LocalDate JULY_30 = JULY_28.plusDays(2);
    private static final LocalDate AUGUST_2 = LocalDate.of(2027, 8, 2);

    private final CoverageCalculator calculator = new CoverageCalculator();

    @Test
    void soniasScenario3ForecastIncludesEveryWorkingDayAndFlagsThreeShortfalls() {
        WorkingDayCalculator calendar = new WorkingDayCalculator(Set.of());
        List<LocalDate> soniasWorkingDays = JULY_28.datesUntil(AUGUST_2.plusDays(1))
            .filter(calendar::isWorkingDay)
            .toList();

        Set<LocalDate> karimsAbsence = Set.of(JULY_28.minusDays(2), JULY_28.minusDays(1),
            JULY_28, JULY_29, JULY_30);

        List<CoverageDay> coverage = calculator.check(5, 4, Map.of(KARIM_ID, karimsAbsence),
            SONIA_ID, soniasWorkingDays);

        List<CoverageDay> expectedCoverage = List.of(
            new CoverageDay(JULY_28, 3, 4, true),
            new CoverageDay(JULY_29, 3, 4, true),
            new CoverageDay(JULY_30, 3, 4, true),
            new CoverageDay(AUGUST_2, 4, 4, false)
        );
        assertEquals(expectedCoverage, coverage);
        assertEquals(expectedCoverage.subList(0, 3), CoverageCalculator.belowMinimum(coverage));
    }

    @Test
    void oneDayRequestMeetsMinimumWhenNobodyIsAlreadyAbsent() {
        List<CoverageDay> coverage = calculator.check(5, 4, Map.of(), SONIA_ID, List.of(JULY_28));

        assertEquals(List.of(new CoverageDay(JULY_28, 4, 4, false)), coverage);
        assertTrue(CoverageCalculator.belowMinimum(coverage).isEmpty());
    }

    @Test
    void requesterAlreadyAbsentIsCountedOnceAlongsideOtherAbsentees() {
        Map<Long, Set<LocalDate>> approved = Map.of(
            SONIA_ID, Set.of(JULY_28),
            KARIM_ID, Set.of(JULY_28)
        );

        assertEquals(List.of(new CoverageDay(JULY_28, 3, 4, true)),
            calculator.check(5, 4, approved, SONIA_ID, List.of(JULY_28)));
    }

    @Test
    void minimumEqualToTeamSizeFlagsEvenTheFirstAbsence() {
        assertEquals(List.of(new CoverageDay(JULY_28, 4, 5, true)),
            calculator.check(5, 5, Map.of(), SONIA_ID, List.of(JULY_28)));
    }

    @Test
    void noRequestedWorkingDaysProducesNoForecast() {
        assertTrue(calculator.check(5, 4, Map.of(), SONIA_ID, List.of()).isEmpty());
    }
}
