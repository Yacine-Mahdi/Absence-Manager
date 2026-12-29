package tn.school.absence.domain.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static tn.school.absence.domain.rule.RuleTestData.PAID;
import static tn.school.absence.domain.rule.RuleTestData.TODAY;
import static tn.school.absence.domain.rule.RuleTestData.ctx;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import tn.school.absence.domain.calc.CoverageCalculator;
import tn.school.absence.domain.calc.CoverageDay;

class MinCoverageRuleTest {

    private static final long SONIA_ID = 33L;
    private static final LocalDate JULY_28 = LocalDate.of(2027, 7, 28);
    private static final LocalDate JULY_29 = JULY_28.plusDays(1);
    private static final LocalDate JULY_30 = JULY_28.plusDays(2);
    private static final LocalDate AUGUST_2 = LocalDate.of(2027, 8, 2);

    private final MinCoverageRule rule = new MinCoverageRule();

    @Test
    void soniasShortfallProducesAnAlertWithoutBlocking() {
        var calculator = new CoverageCalculator();
        List<CoverageDay> forecast = calculator.check(5, 4,
            Map.of(32L, Set.of(JULY_28, JULY_29, JULY_30)), SONIA_ID,
            List.of(JULY_28, JULY_29, JULY_30, AUGUST_2));

        List<Violation> violations = new RuleChecker(List.of(rule)).check(withCoverage(forecast));

        assertEquals(1, violations.size());
        Violation alert = violations.getFirst();
        assertEquals(RuleCode.MIN_COVERAGE, alert.code());
        assertEquals(Severity.ALERT, alert.severity());
        assertFalse(RuleChecker.hasBlocking(violations));
        assertEquals("28/07, 29/07, 30/07 : 3 présents sur 4 requis", alert.message());
    }

    @Test
    void alertGroupsOnlyDatesWithTheSameStaffingCounts() {
        var context = withCoverage(List.of(
            new CoverageDay(JULY_28, 3, 4, true),
            new CoverageDay(JULY_29, 3, 4, true),
            new CoverageDay(JULY_30, 2, 4, true),
            new CoverageDay(AUGUST_2, 4, 4, false)
        ));

        assertEquals("28/07, 29/07 : 3 présents sur 4 requis · 30/07 : 2 présents sur 4 requis",
            rule.check(context).orElseThrow().message());
    }

    @Test
    void exactlyMeetingMinimumProducesNoAlert() {
        assertTrue(rule.check(withCoverage(List.of(new CoverageDay(JULY_28, 4, 4, false))))
            .isEmpty());
    }

    @Test
    void contextWithoutForecastProducesNoAlert() {
        assertTrue(rule.check(ctx(PAID, JULY_28, AUGUST_2, 4)).isEmpty());
    }

    private static RequestContext withCoverage(List<CoverageDay> forecast) {
        return new RequestContext(PAID, JULY_28, AUGUST_2, 4, TODAY, SONIA_ID, BigDecimal.TEN,
            false, null, List.of(), forecast);
    }
}
