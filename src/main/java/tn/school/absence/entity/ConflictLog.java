package tn.school.absence.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "conflict_log")
public class ConflictLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long requestId;
    private String ruleCode;
    private String detail;
    private LocalDateTime detectedAt;

    protected ConflictLog() {
    }

    public ConflictLog(Long requestId, String ruleCode, String detail, LocalDateTime detectedAt) {
        this.requestId = requestId;
        this.ruleCode = ruleCode;
        this.detail = detail;
        this.detectedAt = detectedAt;
    }
}