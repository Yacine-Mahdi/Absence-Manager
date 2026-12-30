package tn.school.absence.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.school.absence.domain.calc.WorkingDayCalculator;
import tn.school.absence.entity.*;
import tn.school.absence.repository.*;
import tn.school.absence.web.dto.*;

@Service
public class StatsService {
    private final UserRepository users;
    private final TeamRepository teams;
    private final HolidayRepository holidays;
    private final JdbcTemplate jdbc;

    public StatsService(UserRepository users, TeamRepository teams, HolidayRepository holidays,
            JdbcTemplate jdbc) {
        this.users = users;
        this.teams = teams;
        this.holidays = holidays;
        this.jdbc = jdbc;
    }

    private record Count(Long userId, String typeCode, int days) {
    }

    @Transactional(readOnly = true)
    public TeamStatsDto monthly(Long actorId, Long requestedTeamId, YearMonth month) {
        AppUser actor = users.findById(actorId).orElseThrow();
        Team team = teamOf(actor, requestedTeamId);
        LocalDate from = month.atDay(1);
        LocalDate to = month.atEndOfMonth();

        var calendar = new WorkingDayCalculator(holidays.findByHolidayDateBetweenOrderByHolidayDateAsc(from, to)
                .stream().map(Holiday::getHolidayDate).collect(Collectors.toSet()));
        int workingDays = (int) from.datesUntil(to.plusDays(1)).filter(calendar::isWorkingDay).count();
        List<AppUser> members = users.findByTeamId(team.getId()).stream()
                .filter(AppUser::isActive).sorted(Comparator.comparing(AppUser::getFullName)).toList();

        // absence_days only holds APPROVED working days, so cancelled leave is already gone.
        List<Count> counts = jdbc.query("""
                SELECT user_id, type_code, COUNT(*) AS days FROM absence_days
                WHERE team_id = ? AND day BETWEEN ? AND ?
                GROUP BY user_id, type_code
                """, (rs, n) -> new Count(rs.getLong("user_id"), rs.getString("type_code"), rs.getInt("days")),
                team.getId(), from, to);
        Integer conflicts = jdbc.queryForObject("""
                SELECT COUNT(*) FROM conflict_log c
                JOIN leave_requests r ON r.id = c.request_id
                JOIN users u ON u.id = r.user_id
                WHERE u.team_id = ? AND c.detected_at >= ? AND c.detected_at < ?
                """, Integer.class, team.getId(), from.atStartOfDay(), to.plusDays(1).atStartOfDay());

        Map<String, Integer> byType = new TreeMap<>();
        counts.forEach(c -> byType.merge(c.typeCode(), c.days(), Integer::sum));
        int absentDays = counts.stream().mapToInt(Count::days).sum();
        int possibleDays = members.size() * workingDays;
        double rate = possibleDays == 0 ? 0 : Math.round(absentDays * 1000.0 / possibleDays) / 10.0;

        List<EmployeeStatsDto> employees = members.stream().map(m -> new EmployeeStatsDto(m.getId(),
                m.getFullName(),
                counts.stream().filter(c -> c.userId().equals(m.getId())).mapToInt(Count::days).sum(),
                counts.stream().filter(c -> c.userId().equals(m.getId()) && c.typeCode().equals("PAID"))
                        .mapToInt(Count::days).sum(),
                m.getPaidLeaveBalance())).toList();

        return new TeamStatsDto(team.getId(), team.getName(), month.toString(), members.size(), workingDays,
                absentDays, rate, conflicts == null ? 0 : conflicts,
                byType.entrySet().stream().map(e -> new TypeDaysDto(e.getKey(), e.getValue())).toList(),
                employees);
    }

    private Team teamOf(AppUser actor, Long requestedTeamId) {
        Long teamId = actor.getRole() == Role.HR ? requestedTeamId : actor.getTeamId();
        if (teamId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choisissez une équipe");
        }
        if (requestedTeamId != null && !requestedTeamId.equals(teamId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Équipe introuvable");
        }
        return teams.findById(teamId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Équipe introuvable"));
    }
}
