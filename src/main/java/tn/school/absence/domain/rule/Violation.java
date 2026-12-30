package tn.school.absence.domain.rule;

import java.util.Objects;

/**
 * LE PV : une regle enfreinte
 * le code: contrat
 */
public record Violation(RuleCode code, Severity severity, String message) {

    public Violation {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(severity, "severity");
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("message");
        }
    }


    /** Fabrique pratique : 95 % des règles refusent, on évite de répéter BLOCKING. */
    public static Violation blocking(RuleCode code, String message) {
        return new Violation(code, Severity.BLOCKING, message);
    }


    public static Violation alert(RuleCode code, String message) {
        return new Violation(code, Severity.ALERT, message);
    }
}
