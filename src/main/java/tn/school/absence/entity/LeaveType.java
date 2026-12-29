package tn.school.absence.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "leave_types")
public class LeaveType {
    @Id
    private String code;
    private boolean deductsBalance;
    private boolean requiresJustification;
    private int noticeDays;
    private Integer maxConsecutiveWorkingDays;
    @Column(name = "is_confidential")
    private boolean confidential;

    public String getCode() {
        return code;
    }

    public boolean isDeductsBalance() {
        return deductsBalance;
    }

    public boolean isRequiresJustification() {
        return requiresJustification;
    }

    public int getNoticeDays() {
        return noticeDays;
    }

    public Integer getMaxConsecutiveWorkingDays() {
        return maxConsecutiveWorkingDays;
    }

    public boolean isConfidential() {
        return confidential;
    }
}