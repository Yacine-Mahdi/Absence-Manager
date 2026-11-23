package tn.school.absence.domain.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static tn.school.absence.domain.rule.RuleTestData.ctx;
import static tn.school.absence.domain.rule.RuleTestData.PAID;
import static tn.school.absence.domain.rule.RuleTestData.SICK;
import static tn.school.absence.domain.rule.RuleTestData.TODAY;
import static tn.school.absence.domain.rule.RuleTestData.UNPAID;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class NoticePeriodRuleTest {

    private final Rule rule = new NoticePeriodRule();

    /** Boundary-value testing : juste en dessous, au seuil, juste au-dessus. */
    @ParameterizedTest(name = "départ dans {0} jour(s) -> violation = {1}")
    @CsvSource({"3,true", "6,true", "7,false", "8,false", "-2,true"})
    void paidLeaveNotice(int daysAhead, boolean violated) {
        LocalDate start = TODAY.plusDays(daysAhead);

        Optional<Violation> result = rule.check(ctx(PAID, start, start.plusDays(4), 5));

        assertEquals(violated, result.isPresent());
        result.ifPresent(v -> assertEquals(RuleCode.NOTICE_PERIOD, v.code()));
        // On vérifie le CODE, jamais le message : le message peut être réécrit.
    }

    @Test
    void leaScenario4_paidStartingInThreeDaysIsBlocked() {
        LocalDate start = TODAY.plusDays(3);

        Violation v = rule.check(ctx(PAID, start, start.plusDays(4), 5)).orElseThrow();

        assertEquals(RuleCode.NOTICE_PERIOD, v.code());
        assertEquals(Severity.BLOCKING, v.severity());
    }

    @Test
    void exactlySevenDaysIsAccepted() {
        // 14 juin + 7 = 21 juin 2027. Le ">=" de la règle est	testé ici.
        LocalDate start = LocalDate.of(2027, 6, 21);
        assertTrue(rule.check(ctx(PAID, start, start.plusDays(4), 5)).isEmpty());
    }

    @Test
    void paulScenario4_sickAlreadyStartedIsAccepted() {
        // Paul : 5-7 juillet, déclaré le 6 juillet. SICK.noticeDays = 0.
        RequestContext ctx = new RequestContext(SICK,
            LocalDate.of(2027, 7, 5), LocalDate.of(2027, 7, 7), 3,
            LocalDate.of(2027, 7, 6));

        assertTrue(rule.check(ctx).isEmpty());
    }

    @Test
    void unpaidCanStartTomorrow() {
        // UNPAID.noticeDays = 0 ; possibilité à confirmer dans le Doc ClickUp.
        assertTrue(rule.check(ctx(UNPAID, TODAY.plusDays(1), TODAY.plusDays(2), 1)).isEmpty());
    }
}
