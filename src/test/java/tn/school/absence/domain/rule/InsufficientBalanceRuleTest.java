package tn.school.absence.domain.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static tn.school.absence.domain.rule.RuleTestData.PAID;
import static tn.school.absence.domain.rule.RuleTestData.TODAY;
import static tn.school.absence.domain.rule.RuleTestData.UNPAID;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class InsufficientBalanceRuleTest {

    private static final LocalDate START = LocalDate.of(2027, 8, 9);
    private final Rule rule = new InsufficientBalanceRule();

    @ParameterizedTest
    @CsvSource({"5, true", "8.5, true", "9.0, false", "9.5, false"})
    void paulRequestsNineDays(String balance, boolean blocked) {
        RequestContext context = new RequestContext(PAID, START, START.plusDays(11), 9, TODAY,
            1L, new BigDecimal(balance), false, null, List.of());

        var violation = rule.check(context);

        assertEquals(blocked, violation.isPresent());
        violation.ifPresent(v -> {
            assertEquals(RuleCode.INSUFFICIENT_BALANCE, v.code());
            assertEquals(Severity.BLOCKING, v.severity());
        });
    }

    @Test
    void unpaidLeaveDoesNotCheckBalance() {
        RequestContext context = new RequestContext(UNPAID, START, START, 1, TODAY,
            1L, BigDecimal.ZERO, false, null, List.of());

        assertTrue(rule.check(context).isEmpty());
    }
}
