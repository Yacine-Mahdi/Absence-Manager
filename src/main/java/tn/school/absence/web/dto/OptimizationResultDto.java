package tn.school.absence.web.dto;

import java.time.LocalDate;
import java.util.List;

public record OptimizationResultDto(Long runId, Long teamId, LocalDate windowStart, LocalDate windowEnd,
        int totalValue, int fifoValue, boolean applied, List<OptimizationItemDto> items) {
}
