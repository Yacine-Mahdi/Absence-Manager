package tn.school.absence.domain.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static tn.school.absence.domain.rule.RuleTestData.ctx;
import static tn.school.absence.domain.rule.RuleTestData.PAID;
import static tn.school.absence.domain.rule.RuleTestData.TODAY;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class RuleCheckerTest {

    private final RuleChecker checker =
        new RuleChecker(List.of(new NoticePeriodRule(), new MaxDurationRule()));

    @Test
    void reportsEveryViolationAtOnce() {
        LocalDate start = TODAY.plusDays(3);

        List<Violation> violations = checker.check(ctx(PAID, start, start.plusDays(25), 20));

        assertEquals(2, violations.size());
        assertEquals(List.of(RuleCode.NOTICE_PERIOD, RuleCode.MAX_DURATION),
                     violations.stream().map(Violation::code).toList());
        assertTrue(RuleChecker.hasBlocking(violations));
    }

    @Test
    void validRequestHasNoViolation() {
        List<Violation> violations = checker.check(
            ctx(PAID, LocalDate.of(2027, 6, 21), LocalDate.of(2027, 6, 25), 5));

        assertTrue(violations.isEmpty());
        assertFalse(RuleChecker.hasBlocking(violations));
    }

    @Test
    void alertAloneDoesNotBlock() {
        // Rule est une interface fonctionnelle : une lambda suffit pour simuler
        // la règle de couverture de Sprint 3. C'est à ça que sert Severity.ALERT.
        Rule fakeCoverage = c -> Optional.of(
            new Violation(RuleCode.MIN_COVERAGE, Severity.ALERT, "effectif insuffisant"));
        RuleChecker withAlert = new RuleChecker(List.of(fakeCoverage));

        List<Violation> violations = withAlert.check(
            ctx(PAID, LocalDate.of(2027, 6, 21), LocalDate.of(2027, 6, 25), 5));

        assertEquals(1, violations.size());
        assertFalse(RuleChecker.hasBlocking(violations));
    }
}
