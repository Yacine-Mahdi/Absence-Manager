package tn.school.absence.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import tn.school.absence.domain.model.LeaveTypePolicy;
import tn.school.absence.domain.rule.DateRange;
import tn.school.absence.domain.rule.RequestContext;
import tn.school.absence.domain.rule.RuleChecker;
import tn.school.absence.domain.rule.RuleCode;
import tn.school.absence.domain.rule.Violation;

class RuleConfigTest {

    @Test
    void springProvidesCheckerWithRulesInRejectionOrder() {
        LocalDate start = LocalDate.of(2027, 8, 9);
        LeaveTypePolicy paid = new LeaveTypePolicy("PAID", true, false, 7, 15, false);
        RequestContext paidRequest = new RequestContext(paid, start, start.plusWeeks(3), 16,
            start.minusDays(3), 1L, BigDecimal.valueOf(5), false, null,
            List.of(new DateRange(start, start.plusDays(4))));

        LeaveTypePolicy sick = new LeaveTypePolicy("SICK", false, true, 0, null, true);
        RequestContext sickRequest = new RequestContext(sick, start, start, 1,
            start.plusDays(1), 1L, BigDecimal.ZERO, false, null, List.of());

        try (var spring = new AnnotationConfigApplicationContext(RuleConfig.class)) {
            RuleChecker checker = spring.getBean(RuleChecker.class);

            assertEquals(List.of(RuleCode.MAX_DURATION, RuleCode.NOTICE_PERIOD,
                    RuleCode.INSUFFICIENT_BALANCE, RuleCode.OVERLAP),
                checker.check(paidRequest).stream().map(Violation::code).toList());
            assertEquals(List.of(RuleCode.MISSING_JUSTIFICATION),
                checker.check(sickRequest).stream().map(Violation::code).toList());
        }
    }
}
