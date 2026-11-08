package tn.school.absence.repository;

import java.time.LocalDate;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.school.absence.entity.Holiday;

public interface HolidayRepository extends JpaRepository<Holiday, LocalDate> {}
