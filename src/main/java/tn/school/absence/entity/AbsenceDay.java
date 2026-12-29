package tn.school.absence.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDate;

@Entity
@Table(name = "absence_days")
public class AbsenceDay {

    @Embeddable
    public record Key(Long requestId, LocalDate day) implements Serializable {
    }

    @EmbeddedId
    private Key id;
    private Long userId;
    private Long teamId;
    private String typeCode;

    protected AbsenceDay() {
    } // required by JPA

    public AbsenceDay(Key id, Long userId, Long teamId, String typeCode) {
        this.id = id;
        this.userId = userId;
        this.teamId = teamId;
        this.typeCode = typeCode;
    }

    public Key getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getTeamId() {
        return teamId;
    }

    public String getTypeCode() {
        return typeCode;
    }
}