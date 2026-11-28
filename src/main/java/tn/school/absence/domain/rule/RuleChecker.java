package tn.school.absence.domain.rule;

import java.util.Optional;
import java.util.List;

// passe tous les contrôleurs et rend TOUS les PV
public final class RuleChecker {

    private final List<Rule> rules;

    public RuleChecker(List<Rule> rules) {
        this.rules = List.copyOf(rules);
    }

    public List<Violation> check(RequestContext ctx) {
        return rules.stream()
            .map(rule -> rule.check(ctx))
            .flatMap(Optional::stream) // Optional.empty() disparaît, Optional.of(v) devient v
            .toList();
    }

    public static boolean hasBlocking(List<Violation> violations) {
        return violations.stream()
            .anyMatch(v -> v.severity() == Severity.BLOCKING);
        // Une ALERT seule ne bloque pas : c'est le manager qui confirme.
    }
}
