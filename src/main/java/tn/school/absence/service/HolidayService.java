package tn.school.absence.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tn.school.absence.entity.Holiday;
import tn.school.absence.repository.HolidayRepository;
import tn.school.absence.web.dto.HolidayDto;
import tn.school.absence.web.dto.HolidayRequest;

@Service
public class HolidayService {
    private final HolidayRepository holidayRepository;

    public HolidayService(HolidayRepository holidayRepository) {
        this.holidayRepository = holidayRepository;
    }

    public List<HolidayDto> getHolidaysByYear(int year) {
        LocalDate start = LocalDate.of(year, 1, 1);
        LocalDate end = LocalDate.of(year, 12, 31);

        return holidayRepository.findByHolidayDateBetweenOrderByHolidayDateAsc(start, end)
                .stream()
                .map(h -> new HolidayDto(h.getHolidayDate(), h.getLabel()))
                .toList();
    }

    public List<HolidayDto> getAllHolidays() {

        return holidayRepository.findAll()
                .stream()
                .map(h -> new HolidayDto(h.getHolidayDate(), h.getLabel()))
                .toList();
    }

    public HolidayDto addHoliday(HolidayRequest request) {

        if (holidayRepository.existsById(request.date())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Holiday already exists");
        }

        Holiday holiday = new Holiday();
        holiday.setHolidayDate(request.date());
        holiday.setLabel(request.label());

        Holiday savedHoliday = holidayRepository.save(holiday);
        return new HolidayDto(savedHoliday.getHolidayDate(), savedHoliday.getLabel());

    }

    public HolidayDto updateHoliday(LocalDate date, HolidayRequest request) {
        Holiday holiday = holidayRepository.findById(date)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Holiday not found"));

        holiday.setLabel(request.label());
        Holiday updatedHoliday = holidayRepository.save(holiday);
        return new HolidayDto(updatedHoliday.getHolidayDate(), updatedHoliday.getLabel());
    }

    public void deleteHoliday(LocalDate date) {
        if (!holidayRepository.existsById(date)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Holiday not found");
        }

        holidayRepository.deleteById(date);
    }
}