package tn.school.absence.domain.rule;

/**
 * BLOCKING = on refuse à la saisie
 * ALERT    = on prévient le manager qui confirme (scénario 3)
 * Aucune règle de S1-11 n'utilise ALERT mais le type est prêt pour Sprint 2
 */
public enum Severity { BLOCKING, ALERT }
