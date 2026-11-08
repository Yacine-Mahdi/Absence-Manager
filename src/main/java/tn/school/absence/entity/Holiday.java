package tn.school.absence.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "holidays")
public class Holiday {
    @Id
    private LocalDate holidayDate;
    private String label;

    public LocalDate getHolidayDate() { return holidayDate; }
    public void setHolidayDate(LocalDate holidayDate) { this.holidayDate = holidayDate; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
}
