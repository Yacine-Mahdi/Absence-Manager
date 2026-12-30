package tn.school.absence.domain.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static tn.school.absence.domain.rule.RuleTestData.PAID;
import static tn.school.absence.domain.rule.RuleTestData.TODAY;
import static tn.school.absence.domain.rule.RuleTestData.ctx;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OverlapRuleTest {

    private static final LocalDate AUGUST = LocalDate.of(2027, 8, 1);
    private final Rule rule = new OverlapRule();

    @ParameterizedTest
    @CsvSource({"12, 16, true", "13, 13, true", "14, 16, false", "5, 9, true", "5, 8, false",
        "10, 12, true", "5, 16, true"})
    void checksInclusiveDatesAgainstLeasActiveRequest(int from, int to, boolean blocked) {
        DateRange earlierRequest = new DateRange(AUGUST, AUGUST.plusDays(1));
        DateRange leasRequest = new DateRange(AUGUST.withDayOfMonth(9), AUGUST.withDayOfMonth(13));
        RequestContext context = new RequestContext(PAID, AUGUST.withDayOfMonth(from),
            AUGUST.withDayOfMonth(to), 1, TODAY, 1L, BigDecimal.TEN, false, null,
            List.of(earlierRequest, leasRequest));

        var violation = rule.check(context);

        assertEquals(blocked, violation.isPresent());
        violation.ifPresent(v -> {
            assertEquals(RuleCode.OVERLAP, v.code());
            assertEquals(Severity.BLOCKING, v.severity());
        });
    }

    @Test
    void noActiveRequestsMeansNoOverlap() {
        assertTrue(rule.check(ctx(PAID, AUGUST, AUGUST.plusDays(1), 1)).isEmpty());
    }
}
