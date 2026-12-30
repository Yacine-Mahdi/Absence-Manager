package tn.school.absence.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

import tn.school.absence.domain.calc.WorkingDayCalculator;
import tn.school.absence.entity.AbsenceDay;
import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.Holiday;
import tn.school.absence.entity.LeaveRequest;
import tn.school.absence.entity.RequestStatus;
import tn.school.absence.entity.Team;
import tn.school.absence.repository.AbsenceDayRepository;
import tn.school.absence.repository.HolidayRepository;
import tn.school.absence.repository.TeamRepository;
import tn.school.absence.repository.UserRepository;
import tn.school.absence.web.dto.CoverageDayDto;

@Service
public class CoverageAlertService {

    private final UserRepository users;
    private final TeamRepository teams;
    private final AbsenceDayRepository absenceDays;
    private final HolidayRepository holidays;

    public CoverageAlertService(
            UserRepository users,
            TeamRepository teams,
            AbsenceDayRepository absenceDays,
            HolidayRepository holidays
    ) {
        this.users = users;
        this.teams = teams;
        this.absenceDays = absenceDays;
        this.holidays = holidays;
    }

    // Uses APPROVED absence_days plus the candidate request. S2-06 will swap in
    // CoverageCalculator.check(...) with the published H3 signature.
    public List<CoverageDayDto> alertsFor(LeaveRequest request) {
        AppUser requester = request.getUser();
        if (requester == null || requester.getTeamId() == null) {
            return List.of();
        }
        Team team = teams.findById(requester.getTeamId()).orElse(null);
        if (team == null) {
            return List.of();
        }

        int teamSize = users.findByTeamId(requester.getTeamId()).size();
        List<AbsenceDay> existing = absenceDays.findByTeamAndDayBetween(
                requester.getTeamId(), request.getStartDate(), request.getEndDate()
        );
        Map<LocalDate, Set<Long>> absentByDay = new HashMap<>();
        for (AbsenceDay day : existing) {
            absentByDay.computeIfAbsent(day.getId().day(), k -> new HashSet<>())
                    .add(day.getUserId());
        }

        Set<LocalDate> holidayDates = new HashSet<>();
        for (Holiday holiday : holidays.findByHolidayDateBetweenOrderByHolidayDateAsc(
                request.getStartDate(), request.getEndDate())) {
            holidayDates.add(holiday.getHolidayDate());
        }
        WorkingDayCalculator workingDays = new WorkingDayCalculator(holidayDates);

        List<CoverageDayDto> alerts = new ArrayList<>();
        for (LocalDate day = request.getStartDate();
             !day.isAfter(request.getEndDate());
             day = day.plusDays(1)) {
            if (!workingDays.isWorkingDay(day)) {
                continue;
            }
            Set<Long> absent = absentByDay.getOrDefault(day, new HashSet<>());
            if (request.getStatus() != RequestStatus.APPROVED
                    && !absent.contains(requester.getId())) {
                absent = new HashSet<>(absent);
                absent.add(requester.getId());
            }
            int present = teamSize - absent.size();
            if (present < team.getMinStaff()) {
                alerts.add(new CoverageDayDto(day, present, team.getMinStaff()));
            }
        }
        return alerts;
    }
}
