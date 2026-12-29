package tn.school.absence.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "leave_requests")
public class LeaveRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private AppUser user;
    private String typeCode;
    private LocalDate startDate;
    private LocalDate endDate;
    private int workingDays;
    @Enumerated(EnumType.STRING)
    private RequestStatus status;
    private String rejectionRule;
    private LocalDateTime submittedAt;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decided_by")
    private AppUser decidedBy;
    private LocalDateTime decidedAt;
    private String decisionComment;
    private boolean justificationProvided;
    private String justificationRef;
    private String justificationFileKey;
    private String justificationFileName;
    private String justificationContentType;
    private Long justificationFileSize;
    private Long coverageOverrideBy;
    private Integer priorityScore;
    private Long optimizationRunId;
    private BigDecimal balanceDeductedDays = BigDecimal.ZERO;

    public Long getId() {
        return id;
    }

    public AppUser getUser() {
        return user;
    }

    public void setUser(AppUser user) {
        this.user = user;
    }

    public String getTypeCode() {
        return typeCode;
    }

    public void setTypeCode(String typeCode) {
        this.typeCode = typeCode;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public int getWorkingDays() {
        return workingDays;
    }

    public void setWorkingDays(int workingDays) {
        this.workingDays = workingDays;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public void setStatus(RequestStatus status) {
        this.status = status;
    }

    public String getRejectionRule() {
        return rejectionRule;
    }

    public void setRejectionRule(String rejectionRule) {
        this.rejectionRule = rejectionRule;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public AppUser getDecidedBy() {
        return decidedBy;
    }

    public void setDecidedBy(AppUser decidedBy) {
        this.decidedBy = decidedBy;
    }

    public LocalDateTime getDecidedAt() {
        return decidedAt;
    }

    public void setDecidedAt(LocalDateTime decidedAt) {
        this.decidedAt = decidedAt;
    }

    public String getDecisionComment() {
        return decisionComment;
    }

    public void setDecisionComment(String decisionComment) {
        this.decisionComment = decisionComment;
    }

    public boolean isJustificationProvided() {
        return justificationProvided;
    }

    public void setJustificationProvided(boolean justificationProvided) {
        this.justificationProvided = justificationProvided;
    }

    public String getJustificationRef() {
        return justificationRef;
    }

    public void setJustificationRef(String justificationRef) {
        this.justificationRef = justificationRef;
    }

    public String getJustificationFileKey() {
        return justificationFileKey;
    }

    public void setJustificationFileKey(String justificationFileKey) {
        this.justificationFileKey = justificationFileKey;
    }

    public String getJustificationFileName() {
        return justificationFileName;
    }

    public void setJustificationFileName(String justificationFileName) {
        this.justificationFileName = justificationFileName;
    }

    public String getJustificationContentType() {
        return justificationContentType;
    }

    public void setJustificationContentType(String justificationContentType) {
        this.justificationContentType = justificationContentType;
    }

    public Long getJustificationFileSize() {
        return justificationFileSize;
    }

    public void setJustificationFileSize(Long justificationFileSize) {
        this.justificationFileSize = justificationFileSize;
    }

    public Long getCoverageOverrideBy() {
        return coverageOverrideBy;
    }

    public void setCoverageOverrideBy(Long coverageOverrideBy) {
        this.coverageOverrideBy = coverageOverrideBy;
    }

    public Integer getPriorityScore() {
        return priorityScore;
    }

    public void setPriorityScore(Integer priorityScore) {
        this.priorityScore = priorityScore;
    }

    public Long getOptimizationRunId() {
        return optimizationRunId;
    }

    public void setOptimizationRunId(Long optimizationRunId) {
        this.optimizationRunId = optimizationRunId;
    }

    public BigDecimal getBalanceDeductedDays() {
        return balanceDeductedDays;
    }

    public void setBalanceDeductedDays(BigDecimal balanceDeductedDays) {
        this.balanceDeductedDays = balanceDeductedDays;
    }
}