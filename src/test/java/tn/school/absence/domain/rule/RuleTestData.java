package tn.school.absence.domain.rule;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import tn.school.absence.domain.model.LeaveTypePolicy;


final class RuleTestData {

    static final LeaveTypePolicy PAID   = new LeaveTypePolicy("PAID",   true,  false, 7, 15,   false);
    static final LeaveTypePolicy UNPAID = new LeaveTypePolicy("UNPAID", false, false, 0, null, false);
    static final LeaveTypePolicy SICK   = new LeaveTypePolicy("SICK",   false, true,  0, null, true);

    static final LocalDate TODAY = LocalDate.of(2027, 6, 14); // un lundi

    private RuleTestData() { }

    static RequestContext ctx(LeaveTypePolicy type, LocalDate start, LocalDate end, int days) {
        return ctx(type, start, end, days, TODAY);
    }

    static RequestContext ctx(LeaveTypePolicy type, LocalDate start, LocalDate end, int days,
                              LocalDate today) {
        return new RequestContext(type, start, end, days, today, 1L, BigDecimal.TEN,
            false, null, List.of());
    }
}
