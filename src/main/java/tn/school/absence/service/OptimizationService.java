package tn.school.absence.service;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.school.absence.domain.calc.WorkingDayCalculator;
import tn.school.absence.domain.optim.*;
import tn.school.absence.entity.*;
import tn.school.absence.repository.*;
import tn.school.absence.web.dto.*;

@Service
public class OptimizationService {
    private static final String ALGORITHM = "GREEDY";

    private final LeaveRequestRepository requests;
    private final UserRepository users;
    private final TeamRepository teams;
    private final LeaveTypeRepository types;
    private final AbsenceDayRepository absenceDays;
    private final HolidayRepository holidays;
    private final RequestDecisionService decisions;
    private final AuditService audit;
    private final JdbcTemplate jdbc;
    private final Clock clock;

    public OptimizationService(LeaveRequestRepository requests, UserRepository users,
            TeamRepository teams, LeaveTypeRepository types, AbsenceDayRepository absenceDays,
            HolidayRepository holidays, RequestDecisionService decisions, AuditService audit,
            JdbcTemplate jdbc, Clock clock) {
        this.requests = requests;
        this.users = users;
        this.teams = teams;
        this.types = types;
        this.absenceDays = absenceDays;
        this.holidays = holidays;
        this.decisions = decisions;
        this.audit = audit;
        this.jdbc = jdbc;
        this.clock = clock;
    }

    private record Run(Long id, Long teamId, LocalDate windowStart, LocalDate windowEnd,
            int totalValue, int fifoValue, boolean applied) {
    }

    private record Plan(List<OptimizationItemDto> items, int totalValue, int fifoValue) {
    }

    @Transactional
    public OptimizationResultDto run(Long actorId, OptimizationRequest body) {
        AppUser actor = users.findById(actorId).orElseThrow();
        if (body.windowEnd().isBefore(body.windowStart())
                || body.windowStart().plusDays(92).isBefore(body.windowEnd())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La période doit être valide et ne pas dépasser 92 jours");
        }
        Team team = teamOf(actor, body.teamId());
        Plan plan = plan(actor, team, body.windowStart(), body.windowEnd());

        var keys = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement("""
                    INSERT INTO optimization_runs
                      (team_id, window_start, window_end, algorithm, total_value, fifo_value,
                       created_by, created_at, applied)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, FALSE)
                    """, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, team.getId());
            ps.setDate(2, Date.valueOf(body.windowStart()));
            ps.setDate(3, Date.valueOf(body.windowEnd()));
            ps.setString(4, ALGORITHM);
            ps.setInt(5, plan.totalValue());
            ps.setInt(6, plan.fifoValue());
            ps.setLong(7, actorId);
            ps.setObject(8, LocalDateTime.now(clock));
            return ps;
        }, keys);
        Long runId = keys.getKey().longValue();
        return new OptimizationResultDto(runId, team.getId(), body.windowStart(), body.windowEnd(),
                plan.totalValue(), plan.fifoValue(), false, plan.items());
    }

    @Transactional
    public OptimizationResultDto apply(Long actorId, Long runId) {
        AppUser actor = users.findById(actorId).orElseThrow();
        Run run = lockRun(runId);
        Team team = teamOf(actor, run.teamId());
        if (run.applied()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette optimisation a déjà été appliquée");
        }
        Plan plan = plan(actor, team, run.windowStart(), run.windowEnd());
        // The proposal is not stored: a different value means the pending requests changed meanwhile.
        if (plan.totalValue() != run.totalValue() || plan.fifoValue() != run.fifoValue()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Les demandes ont changé depuis l'optimisation : relancez-la");
        }

        for (OptimizationItemDto item : plan.items()) {
            DecisionResult result = item.granted()
                    ? decisions.approve(actorId, item.requestId(), false)
                    : decisions.reject(actorId, item.requestId(),
                            "Non retenue par l'optimisation (score " + item.score() + ")");
            if (result.status() != HttpStatus.OK) {
                // Rolls back the whole plan: it is applied completely or not at all.
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "La demande " + item.requestId() + " ne peut plus être décidée : relancez l'optimisation");
            }
            LeaveRequest r = requests.findById(item.requestId()).orElseThrow();
            r.setPriorityScore(item.score());
            r.setOptimizationRunId(runId);
        }
        jdbc.update("UPDATE optimization_runs SET applied = TRUE WHERE id = ?", runId);
        audit.record(actorId, "OPTIMIZE", "OPTIMIZATION_RUN", runId, null, Map.of(
                "teamId", team.getId(), "totalValue", plan.totalValue(), "fifoValue", plan.fifoValue()));
        return new OptimizationResultDto(runId, team.getId(), run.windowStart(), run.windowEnd(),
                plan.totalValue(), plan.fifoValue(), true, plan.items());
    }

    private Plan plan(AppUser actor, Team team, LocalDate windowStart, LocalDate windowEnd) {
        LocalDate today = LocalDate.now(clock);
        List<AppUser> members = users.findByTeamId(team.getId()).stream().filter(AppUser::isActive).toList();
        Set<Long> memberIds = members.stream().map(AppUser::getId).collect(Collectors.toSet());

        List<LeaveRequest> pending = requests.findByTeamAndStatus(team.getId(), RequestStatus.PENDING).stream()
                .filter(r -> !r.getStartDate().isAfter(windowEnd) && !r.getEndDate().isBefore(windowStart))
                .filter(r -> !r.getUser().getId().equals(actor.getId()))
                // A manager's request is decided by HR only.
                .filter(r -> actor.getRole() == Role.HR || r.getUser().getRole() != Role.MANAGER)
                .toList();
        if (pending.isEmpty()) {
            return new Plan(List.of(), 0, 0);
        }

        LocalDate from = pending.stream().map(LeaveRequest::getStartDate).min(LocalDate::compareTo).orElseThrow();
        LocalDate to = pending.stream().map(LeaveRequest::getEndDate).max(LocalDate::compareTo).orElseThrow();
        var calendar = new WorkingDayCalculator(holidays.findByHolidayDateBetweenOrderByHolidayDateAsc(from, to)
                .stream().map(Holiday::getHolidayDate).collect(Collectors.toSet()));
        Map<Long, Set<LocalDate>> approved = absenceDays.findByTeamAndDayBetween(team.getId(), from, to).stream()
                .filter(a -> memberIds.contains(a.getUserId()))
                .collect(Collectors.groupingBy(AbsenceDay::getUserId,
                        Collectors.mapping(a -> a.getId().day(), Collectors.toSet())));

        Map<Long, OptimizationItemDto> rowById = new LinkedHashMap<>();
        List<OptimizationCandidate> candidates = new ArrayList<>();
        for (LeaveRequest r : pending) {
            AppUser user = r.getUser();
            List<LocalDate> days = r.getStartDate().datesUntil(r.getEndDate().plusDays(1))
                    .filter(calendar::isWorkingDay).toList();
            LocalDate lastYear = r.getStartDate().minusYears(1);
            boolean rotation = !absenceDays.existsForUserBetween(user.getId(),
                    lastYear.withDayOfMonth(1), lastYear.withDayOfMonth(lastYear.lengthOfMonth()));
            int seniority = Period.between(user.getHireDate(), today).getYears();
            int score = PriorityScore.of(rotation, seniority);
            candidates.add(new OptimizationCandidate(r.getId(), user.getId(), score, days,
                    r.getSubmittedAt(), hasBalance(user, r.getTypeCode(), days.size())));
            rowById.put(r.getId(), new OptimizationItemDto(r.getId(), user.getFullName(), r.getTypeCode(),
                    r.getStartDate(), r.getEndDate(), days.size(), rotation, seniority, score, false, false));
        }

        Set<Long> granted = GreedyOptimizer.select(members.size(), team.getMinStaff(), approved, candidates);
        Set<Long> fifo = FifoBaseline.select(members.size(), team.getMinStaff(), approved, candidates);
        List<OptimizationItemDto> items = rowById.values().stream()
                .map(i -> new OptimizationItemDto(i.requestId(), i.employeeName(), i.typeCode(), i.startDate(),
                        i.endDate(), i.workingDays(), i.rotation(), i.seniorityYears(), i.score(),
                        granted.contains(i.requestId()), fifo.contains(i.requestId())))
                .sorted(Comparator.comparingInt(OptimizationItemDto::score).reversed())
                .toList();
        return new Plan(items, GreedyOptimizer.value(candidates, granted), GreedyOptimizer.value(candidates, fifo));
    }

    private boolean hasBalance(AppUser user, String typeCode, int workingDays) {
        LeaveType type = types.findById(typeCode).orElseThrow();
        return !type.isDeductsBalance()
                || user.getPaidLeaveBalance().compareTo(BigDecimal.valueOf(workingDays)) >= 0;
    }

    // HR picks any team; a manager only gets their own. Others' teams answer 404 (no leak).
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

    private Run lockRun(Long runId) {
        return jdbc.query("""
                SELECT id, team_id, window_start, window_end, total_value, fifo_value, applied
                FROM optimization_runs WHERE id = ? FOR UPDATE
                """, (rs, n) -> new Run(rs.getLong("id"), rs.getLong("team_id"),
                rs.getDate("window_start").toLocalDate(), rs.getDate("window_end").toLocalDate(),
                rs.getInt("total_value"), rs.getInt("fifo_value"), rs.getBoolean("applied")), runId)
                .stream().findFirst().orElseThrow(
                        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Optimisation introuvable"));
    }
}
