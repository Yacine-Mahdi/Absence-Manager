package tn.school.absence.domain.rule;

import java.time.format.DateTimeFormatter;
import java.util.Optional;

public final class OverlapRule implements Rule {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    @Override
    public Optional<Violation> check(RequestContext ctx) {
        DateRange requested = new DateRange(ctx.start(), ctx.end());
        for (DateRange active : ctx.activeRequests()) {
            if (requested.overlaps(active)) {
                return Optional.of(Violation.blocking(RuleCode.OVERLAP,
                    "La période demandée chevauche une demande existante du "
                        + active.start().format(DATE_FORMAT) + " au "
                        + active.end().format(DATE_FORMAT)));
            }
        }
        return Optional.empty();
    }
}
