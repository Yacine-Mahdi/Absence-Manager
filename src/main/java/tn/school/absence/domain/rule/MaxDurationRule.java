package tn.school.absence.domain.rule;

import java.util.Optional;

//Durée maximale : 15 jours ouvrés pour PAID, aucune limite sinon
public final class MaxDurationRule implements Rule {

    @Override
    public Optional<Violation> check(RequestContext ctx) {
        if (!ctx.type().hasMaxDuration()) {
            return Optional.empty(); // null en base = pas de limite (SICK, UNPAID...)
        }
        int max = ctx.type().maxConsecutiveWorkingDays();

        if (ctx.workingDays() <= max) {
            return Optional.empty();
        }

        return Optional.of(Violation.blocking(RuleCode.MAX_DURATION,
            "Durée maximale de " + max + " jours ouvrés dépassée ("
                + ctx.workingDays() + " demandés)"));
    }
}
