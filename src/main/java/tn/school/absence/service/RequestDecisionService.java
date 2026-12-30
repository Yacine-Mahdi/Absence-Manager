package tn.school.absence.service;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.school.absence.domain.calc.*;
import tn.school.absence.domain.model.LeaveTypePolicy;
import tn.school.absence.domain.rule.*;
import tn.school.absence.entity.*;
import tn.school.absence.repository.*;
import tn.school.absence.web.dto.*;

@Service
public class RequestDecisionService {
    private final LeaveRequestRepository requests;
    private final UserRepository users;
    private final TeamRepository teams;
    private final LeaveTypeRepository types;
    private final AbsenceDayRepository absenceDays;
    private final HolidayRepository holidays;
    private final AuditService audit;
    private final NotificationService notifications;
    private final Clock clock;

    public RequestDecisionService(LeaveRequestRepository requests, UserRepository users,
            TeamRepository teams, LeaveTypeRepository types, AbsenceDayRepository absenceDays,
            HolidayRepository holidays, AuditService audit,
            NotificationService notifications, Clock clock) {
        this.requests = requests;
        this.users = users;
        this.teams = teams;
        this.types = types;
        this.absenceDays = absenceDays;
        this.holidays = holidays;
        this.audit = audit;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Transactional
    public DecisionResult approve(Long actorId, Long requestId, boolean coverageConfirmed) {
        AppUser actor = users.findById(actorId).orElseThrow();
        LeaveRequest r = lockRequest(requestId);
        DecisionResult refused = checkAllowed(actor, r);
        if (refused != null)
            return refused;

        AppUser requester = users.findByIdForUpdate(r.getUser().getId()).orElseThrow();
        LeaveType type = types.findById(r.getTypeCode()).orElseThrow();

        var balance = new InsufficientBalanceRule().check(new RequestContext(
                new LeaveTypePolicy(type.getCode(), type.isDeductsBalance(),
                        type.isRequiresJustification(), type.getNoticeDays(),
                        type.getMaxConsecutiveWorkingDays(), type.isConfidential()),
                r.getStartDate(), r.getEndDate(), r.getWorkingDays(), LocalDate.now(clock),
                requester.getId(), requester.getPaidLeaveBalance(),
                r.isJustificationProvided(), r.getJustificationRef(), List.of()));
        if (balance.isPresent()) {
            return new DecisionResult(HttpStatus.CONFLICT,
                    new ApiError("INSUFFICIENT_BALANCE", balance.get().message()));
        }

        List<LocalDate> days = workingDays(r.getStartDate(), r.getEndDate());
        List<CoverageDay> below = belowMinimum(requester, r, days);
        if (!below.isEmpty() && !coverageConfirmed) {
            var format = DateTimeFormatter.ofPattern("dd/MM");
            String message = "Effectif minimum non respecté : " + below.stream()
                    .map(d -> d.date().format(format) + " (" + d.present() + "/" + d.required() + ")")
                    .collect(Collectors.joining(", "));
            return new DecisionResult(HttpStatus.CONFLICT, new CoverageAlertError(
                    "MIN_COVERAGE", message, below.stream()
                            .map(d -> new CoverageDayDto(d.date(), d.present(), d.required()))
                            .toList()));
        }
        if (!below.isEmpty()) {
            r.setCoverageOverrideBy(actorId);
        }

        decide(r, actor, RequestStatus.APPROVED);
        absenceDays.saveAll(days.stream()
                .map(d -> new AbsenceDay(new AbsenceDay.Key(r.getId(), d), requester.getId(),
                        requester.getTeamId(), r.getTypeCode()))
                .toList());
        if (type.isDeductsBalance()) {
            var deducted = java.math.BigDecimal.valueOf(r.getWorkingDays());
            requester.setPaidLeaveBalance(requester.getPaidLeaveBalance().subtract(deducted));
            r.setBalanceDeductedDays(deducted);
        }
        return finish(actorId, "APPROVE", r, requester);
    }

    @Transactional
    public DecisionResult reject(Long actorId, Long requestId, String comment) {
        AppUser actor = users.findById(actorId).orElseThrow();
        LeaveRequest r = lockRequest(requestId);
        DecisionResult refused = checkAllowed(actor, r);
        if (refused != null)
            return refused;

        decide(r, actor, RequestStatus.REJECTED);
        r.setDecisionComment(comment);
        return finish(actorId, "REJECT", r, r.getUser());
    }

    private LeaveRequest lockRequest(Long id) {
        return requests.findByIdForUpdate(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Demande introuvable"));
    }

    // Returns null when the actor may decide
    private DecisionResult checkAllowed(AppUser actor, LeaveRequest r) {
        AppUser requester = r.getUser();
        if (actor.getId().equals(requester.getId())) {
            return new DecisionResult(HttpStatus.FORBIDDEN, new ApiError("SELF_APPROVAL",
                    "Vous ne pouvez pas décider de votre propre demande"));
        }
        if (actor.getRole() != Role.HR) {
            boolean sameTeam = actor.getRole() == Role.MANAGER
                    && Objects.equals(actor.getTeamId(), requester.getTeamId());
            if (!sameTeam) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Demande introuvable");
            }
            if (requester.getRole() == Role.MANAGER) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Seul le service RH décide de la demande d'un manager");
            }
        }
        if (r.getStatus() != RequestStatus.PENDING) {
            return new DecisionResult(HttpStatus.CONFLICT,
                    new ApiError(null, "Cette demande a déjà été traitée"));
        }
        return null;
    }

    private void decide(LeaveRequest r, AppUser actor, RequestStatus status) {
        r.setStatus(status);
        r.setDecidedBy(actor);
        r.setDecidedAt(LocalDateTime.now(clock));
    }

    private DecisionResult finish(Long actorId, String action, LeaveRequest r, AppUser requester) {
        audit.record(actorId, action, "LEAVE_REQUEST", r.getId(), requester.getId(),
                Map.of("status", r.getStatus().name(), "type", r.getTypeCode()));
        notifications.decisionMade(r);
        return new DecisionResult(HttpStatus.OK, LeaveRequestDto.from(r));
    }

    private List<LocalDate> workingDays(LocalDate start, LocalDate end) {
        var calculator = new WorkingDayCalculator(holidays
                .findByHolidayDateBetweenOrderByHolidayDateAsc(start, end).stream()
                .map(Holiday::getHolidayDate).collect(Collectors.toSet()));
        return start.datesUntil(end.plusDays(1)).filter(calculator::isWorkingDay).toList();
    }

    private List<CoverageDay> belowMinimum(AppUser requester, LeaveRequest r, List<LocalDate> days) {
        Team team = teams.findById(requester.getTeamId()).orElseThrow();
        Set<Long> members = users.findByTeamId(team.getId()).stream()
                .filter(AppUser::isActive).map(AppUser::getId).collect(Collectors.toSet());
        Map<Long, Set<LocalDate>> absences = absenceDays
                .findByTeamAndDayBetween(team.getId(), r.getStartDate(), r.getEndDate()).stream()
                .filter(a -> members.contains(a.getUserId()))
                .collect(Collectors.groupingBy(AbsenceDay::getUserId,
                        Collectors.mapping(a -> a.getId().day(), Collectors.toSet())));
        return CoverageCalculator.belowMinimum(new CoverageCalculator().check(
                members.size(), team.getMinStaff(), absences, requester.getId(), days));
    }
}