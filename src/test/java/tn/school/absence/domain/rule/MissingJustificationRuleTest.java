package tn.school.absence.domain.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static tn.school.absence.domain.rule.RuleTestData.PAID;
import static tn.school.absence.domain.rule.RuleTestData.SICK;
import static tn.school.absence.domain.rule.RuleTestData.ctx;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class MissingJustificationRuleTest {

    private static final LocalDate START = LocalDate.of(2027, 7, 5);
    private final Rule rule = new MissingJustificationRule();

    @Test
    void referenceAloneDoesNotConfirmSickLeaveJustification() {
        Violation violation = rule.check(sickRequest(false, "CERT-42")).orElseThrow();

        assertEquals(RuleCode.MISSING_JUSTIFICATION, violation.code());
        assertEquals(Severity.BLOCKING, violation.severity());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void confirmedJustificationStillNeedsAReference(String reference) {
        Violation missingReference = rule.check(sickRequest(true, reference)).orElseThrow();
        Violation missingConfirmation = rule.check(sickRequest(false, reference)).orElseThrow();

        assertEquals(RuleCode.MISSING_JUSTIFICATION, missingReference.code());
        assertEquals(Severity.BLOCKING, missingReference.severity());
        assertNotEquals(missingConfirmation.message(), missingReference.message());
    }

    @Test
    void confirmedJustificationWithReferenceIsAccepted() {
        assertTrue(rule.check(sickRequest(true, "CERT-42")).isEmpty());
    }

    @Test
    void paidLeaveDoesNotRequireJustification() {
        assertTrue(rule.check(ctx(PAID, START, START.plusDays(2), 3)).isEmpty());
    }

    private static RequestContext sickRequest(boolean provided, String reference) {
        return new RequestContext(SICK, START, START.plusDays(2), 3, START.plusDays(1),
            1L, BigDecimal.ZERO, provided, reference, List.of());
    }
}
