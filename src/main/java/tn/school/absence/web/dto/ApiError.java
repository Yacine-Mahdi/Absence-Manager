package tn.school.absence.web.dto;

/** Error body. `rule` is set for business-rule violations (e.g. NOTICE_PERIOD). */
public record ApiError(String rule, String message) {}
