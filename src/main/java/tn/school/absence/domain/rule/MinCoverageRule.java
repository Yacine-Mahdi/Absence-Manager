package tn.school.absence.domain.rule;

import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Optional;
import java.util.StringJoiner;

import tn.school.absence.domain.calc.CoverageCalculator;
import tn.school.absence.domain.calc.CoverageDay;

public final class MinCoverageRule implements Rule {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM");

    @Override
    public Optional<Violation> check(RequestContext ctx) {
        var datesByStaffing = new LinkedHashMap<String, StringJoiner>();
        for (CoverageDay day : CoverageCalculator.belowMinimum(ctx.coverage())) {
            datesByStaffing.computeIfAbsent(staffingSummary(day), summary -> new StringJoiner(", "))
                .add(day.date().format(DATE_FORMAT));
        }
        if (datesByStaffing.isEmpty()) {
            return Optional.empty();
        }

        StringJoiner message = new StringJoiner(" · ");
        datesByStaffing.forEach((staffing, dates) -> message.add(dates + " : " + staffing));
        return Optional.of(Violation.alert(RuleCode.MIN_COVERAGE, message.toString()));
    }

    private static String staffingSummary(CoverageDay day) {
        String present = day.present() > 1 ? " présents sur " : " présent sur ";
        return day.present() + present + day.required() + " requis";
    }
}
