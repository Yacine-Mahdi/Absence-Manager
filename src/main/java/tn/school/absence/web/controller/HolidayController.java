package tn.school.absence.web.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tn.school.absence.service.HolidayService;
import tn.school.absence.web.dto.HolidayDto;
import tn.school.absence.web.dto.HolidayRequest;

import java.time.LocalDate;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@RestController
@RequestMapping("/api")
public class HolidayController {
    private final HolidayService holidayService;

    public HolidayController(HolidayService holidayService) {
        this.holidayService = holidayService;
    }

    @GetMapping("/AllHolidays")
    public List<HolidayDto> getAllHolidays() {
        return holidayService.getAllHolidays();
    }

    @GetMapping("/holidays")
    public List<HolidayDto> getHolidaysByYear(@RequestParam int year) {
        return holidayService.getHolidaysByYear(year);
    }

    @PutMapping("/hr/holidays/{date}")
    @PreAuthorize("hasRole('HR')")
    public HolidayDto updateHoliday(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date, // format
            // iso
           @Valid @RequestBody HolidayRequest request) {

        return holidayService.updateHoliday(date, request);

    }

    @PostMapping("/hr/holidays")
    @PreAuthorize("hasRole('HR')")
    public ResponseEntity<HolidayDto> addHoliday(@Valid @RequestBody HolidayRequest request) {

        HolidayDto result = holidayService.addHoliday(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    @DeleteMapping("/hr/holidays/{date}")
    @PreAuthorize("hasRole('HR')")
    public ResponseEntity<Void> deleteHoliday(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        holidayService.deleteHoliday(date);
        return ResponseEntity.noContent().build();
    }

}
