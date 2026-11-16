package tn.school.absence.service;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import tn.school.absence.domain.calc.WorkingDayCalculator;
import tn.school.absence.entity.Holiday;
import tn.school.absence.repository.HolidayRepository;

@Service
public class WorkingDayService {

    private final HolidayRepository holidayRepository;

    public WorkingDayService(HolidayRepository holidayRepository) {
        this.holidayRepository = holidayRepository;
    }

    /** Working days from start to end (both included), holidays are read from the database. */
    public int countWorkingDays(LocalDate start, LocalDate end) {
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("end before start");
        }

        List<Holiday> holidays = holidayRepository
                .findByHolidayDateBetweenOrderByHolidayDateAsc(start, end);

        Set<LocalDate> holidayDates = new HashSet<>();
        for (Holiday holiday : holidays) {
            holidayDates.add(holiday.getHolidayDate());
        }

        WorkingDayCalculator calculator = new WorkingDayCalculator(holidayDates);
        return calculator.count(start, end);
    }
}

