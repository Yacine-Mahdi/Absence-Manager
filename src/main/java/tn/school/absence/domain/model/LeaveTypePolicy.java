package tn.school.absence.domain.model;

import java.util.Objects;

public record LeaveTypePolicy(
        String code,
        boolean deductsBalance,          // Sprint 2 : règle de solde
        boolean requiresJustification,   // Sprint 2 : règle de justificatif
        int noticeDays,                  // 0 = aucun préavis (jamais null !!!)
        Integer maxConsecutiveWorkingDays, // null = aucune limite
        boolean confidential) {          // Sprint 2 : calendrier, DTO...


    public LeaveTypePolicy {
        Objects.requireNonNull(code, "code");
        if (noticeDays < 0) {
            throw new IllegalArgumentException("noticeDays < 0");
        }
        if (maxConsecutiveWorkingDays != null && maxConsecutiveWorkingDays < 1) {
            throw new IllegalArgumentException("maxConsecutiveWorkingDays < 1");
        }
    }

    /**pour écrire "!= null" dans chaque règle. */
    public boolean hasMaxDuration() {
        return maxConsecutiveWorkingDays != null;
    }
}
