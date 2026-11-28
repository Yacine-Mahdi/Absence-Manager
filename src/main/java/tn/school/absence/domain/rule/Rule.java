package tn.school.absence.domain.rule;

import java.util.Optional;

/**
 * UN CONTRÔLEUR
 *  Interface fonctionnelle
 * Règle d'or : ne fait que lire ctx et rendre un verdict.
 */
public interface Rule {
    /** Optional.empty() = ça passe ; Optional.of(violation) = PV. */
    Optional<Violation> check(RequestContext ctx);
}
