package tn.school.absence.domain.rule;

import java.math.BigDecimal;
import java.util.Optional;

public final class InsufficientBalanceRule implements Rule {

    @Override
    public Optional<Violation> check(RequestContext ctx) {
        if (!ctx.type().deductsBalance()
                || ctx.balance().compareTo(BigDecimal.valueOf(ctx.workingDays())) >= 0) {
            return Optional.empty();
        }

        String availableDays = ctx.balance().stripTrailingZeros().toPlainString().replace('.', ',');
        return Optional.of(Violation.blocking(RuleCode.INSUFFICIENT_BALANCE,
            "Solde insuffisant : " + availableDays + " jours disponibles, "
                + ctx.workingDays() + " demandés"));
    }
}
