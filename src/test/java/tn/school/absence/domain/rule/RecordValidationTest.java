package tn.school.absence.domain.rule;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static tn.school.absence.domain.rule.RuleTestData.ctx;
import static tn.school.absence.domain.rule.RuleTestData.PAID;
import static tn.school.absence.domain.rule.RuleTestData.TODAY;

import org.junit.jupiter.api.Test;

import tn.school.absence.domain.model.LeaveTypePolicy;

/** On jette une exception ici, mais seulement pour des erreurs de programmation. */
class RecordValidationTest {

    @Test void endBeforeStartIsRejected() {
        assertThrows(IllegalArgumentException.class,
            () -> ctx(PAID, TODAY.plusDays(1), TODAY, 1));
    }

    @Test void negativeWorkingDaysIsRejected() {
        assertThrows(IllegalArgumentException.class,
            () -> ctx(PAID, TODAY, TODAY, -1));
    }

    @Test void nullTodayIsRejected() {
        // Objects.requireNonNull -> NullPointerException, pas IllegalArgumentException.
        assertThrows(NullPointerException.class,
            () -> ctx(PAID, TODAY, TODAY, 1, null));
    }

    @Test void negativeNoticeDaysIsRejected() {
        assertThrows(IllegalArgumentException.class,
            () -> new LeaveTypePolicy("X", false, false, -1, null, false));
    }

    @Test void zeroMaxDurationIsRejected() {
        // 0 est interdit : utilisez null pour "pas de limite".
        assertThrows(IllegalArgumentException.class,
            () -> new LeaveTypePolicy("X", false, false, 0, 0, false));
    }

    @Test void blankViolationMessageIsRejected() {
        assertThrows(IllegalArgumentException.class,
            () -> Violation.blocking(RuleCode.NOTICE_PERIOD, "   "));
    }
}
