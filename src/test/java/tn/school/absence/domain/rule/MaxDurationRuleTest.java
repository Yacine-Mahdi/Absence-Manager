package tn.school.absence.domain.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static tn.school.absence.domain.rule.RuleTestData.ctx;
import static tn.school.absence.domain.rule.RuleTestData.PAID;
import static tn.school.absence.domain.rule.RuleTestData.SICK;
import static tn.school.absence.domain.rule.RuleTestData.UNPAID;
import tn.school.absence.domain.model.LeaveTypePolicy;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class MaxDurationRuleTest {

    private final Rule rule = new MaxDurationRule();

    /** Les dates ne servent qu'à fabriquer un contexte valide : la règle ne lit que workingDays. */
    private static RequestContext withDays(LeaveTypePolicy type, int workingDays) {
        return ctx(type, LocalDate.of(2027, 8, 9), LocalDate.of(2027, 10, 1), workingDays);
    }

    @Test
    void exactlyFifteenWorkingDaysIsAccepted() {
        assertTrue(rule.check(withDays(PAID, 15)).isEmpty());
    }

    @Test
    void sixteenWorkingDaysIsBlocked() {
        Violation v = rule.check(withDays(PAID, 16)).orElseThrow();
        assertEquals(RuleCode.MAX_DURATION, v.code());
        assertEquals(Severity.BLOCKING, v.severity());
    }

    @Test
    void paulScenario3NineDaysIsAccepted() {
        // Son problème au scénario 3 est le SOLDE (5 dispo, 9 demandés), pas la durée.
        assertTrue(rule.check(withDays(PAID, 9)).isEmpty());
    }

    @Test
    void sickFortyDaysHasNoLimit() {
        assertTrue(rule.check(withDays(SICK, 40)).isEmpty());
    }

    @Test
    void unpaidFortyDaysHasNoLimit_nullMaximum() {
        assertTrue(rule.check(withDays(UNPAID, 40)).isEmpty());
    }
}
