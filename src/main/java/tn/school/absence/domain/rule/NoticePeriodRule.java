package tn.school.absence.domain.rule;

import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * préavis : PAID a 7 dans la table leave_types, les autres types ont 0
 * on lit donc ctx.type().noticeDays() : si demain RH change la valeur en base
 * la regle suit sans modification de code. C'est tout l'interet du record
 */
public final class NoticePeriodRule implements Rule {

    @Override
    public Optional<Violation> check(RequestContext ctx) {
        int required = ctx.type().noticeDays();
        if (required == 0) {
            return Optional.empty(); // SICK / BIRTH / UNPAID : déclaration après coup
        }

        // ATTENTION : jours CALENDAIRES et pas jours ouvres
        long daysAhead = ChronoUnit.DAYS.between(ctx.today(), ctx.start());

        if (daysAhead >= required) {
            return Optional.empty();
        }

        String detail = daysAhead < 0
            ? "la demande commence dans le passé"
            : "la demande commence dans " + daysAhead + " jour(s)";
        return Optional.of(Violation.blocking(RuleCode.NOTICE_PERIOD,
            "Délai de prévenance de " + required + " jours non respecté : " + detail));
    }
}
