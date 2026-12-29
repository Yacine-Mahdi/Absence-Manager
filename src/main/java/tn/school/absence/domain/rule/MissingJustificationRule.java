package tn.school.absence.domain.rule;

import java.util.Optional;

public final class MissingJustificationRule implements Rule {

    @Override
    public Optional<Violation> check(RequestContext ctx) {
        if (!ctx.type().requiresJustification()) {
            return Optional.empty();
        }
        if (!ctx.justificationProvided()) {
            return Optional.of(Violation.blocking(RuleCode.MISSING_JUSTIFICATION,
                "Veuillez confirmer que le justificatif a été fourni."));
        }
        if (ctx.justificationRef() == null || ctx.justificationRef().isBlank()) {
            return Optional.of(Violation.blocking(RuleCode.MISSING_JUSTIFICATION,
                "Veuillez renseigner la référence du justificatif."));
        }
        return Optional.empty();
    }
}
