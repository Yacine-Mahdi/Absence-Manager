package tn.school.absence.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tn.school.absence.domain.calc.WorkingDayCalculator;

/** Numbers come from the PDF scenarios (2027 dates, 13 August is a holiday). */
class WorkingDayCalculatorTest {

    private final WorkingDayCalculator calc = new WorkingDayCalculator(
        Set.of(LocalDate.of(2027, 7, 25), LocalDate.of(2027, 8, 13)));

    private static LocalDate d(int month, int day) { return LocalDate.of(2027, month, day); }

    @Test void leaRequestIs4Days_scenario2() {
        assertEquals(4, calc.count(d(8, 9), d(8, 13)));          // Mon 9 - Fri 13, 13th is a holiday
    }

    @Test void karimRequestIs3Days_weekendExcluded_scenario2() {
        assertEquals(3, calc.count(d(8, 6), d(8, 10)));          // Fri 6 - Tue 10
    }

    @Test void paulRequestIs9Days_scenario3() {
        assertEquals(9, calc.count(d(8, 9), d(8, 20)));          // Mon 9 - Fri 20 with the 13th off
    }

    @Test void soniaRequestIs4Days_scenario3() {
        assertEquals(4, calc.count(d(7, 28), d(8, 2)));          // Wed 28 Jul - Mon 2 Aug
    }

    @Test void competingWeekIs5Days_scenario5() {
        assertEquals(5, calc.count(d(8, 16), d(8, 20)));
    }

    @Test void julyHas22WorkingDays_scenario6() {
        assertEquals(22, calc.count(d(7, 1), d(7, 31)));         // 25 July is a Sunday
    }

    @Test void endBeforeStartIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> calc.count(d(8, 10), d(8, 9)));
    }
}
