package tn.school.absence.service;

import java.time.*;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.school.absence.domain.model.LeaveTypePolicy;
import tn.school.absence.domain.rule.*;
import tn.school.absence.entity.*;
import tn.school.absence.repository.*;
import tn.school.absence.web.dto.*;

@Service
public class LeaveRequestService {
    private final UserRepository users;
    private final LeaveTypeRepository types;
    private final LeaveRequestRepository requests;
    private final ConflictLogRepository conflicts;
    private final WorkingDayService workingDays;
    private final RuleChecker ruleChecker;
    private final AuditService audit;
    private final NotificationService notifications;
    private final Clock clock;

    public LeaveRequestService(UserRepository users, LeaveTypeRepository types,
            LeaveRequestRepository requests, ConflictLogRepository conflicts,
            WorkingDayService workingDays, RuleChecker ruleChecker, AuditService audit,
            NotificationService notifications, Clock clock) {
        this.users = users;
        this.types = types;
        this.requests = requests;
        this.conflicts = conflicts;
        this.workingDays = workingDays;
        this.ruleChecker = ruleChecker;
        this.audit = audit;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Transactional
    public SubmitResult submit(Long userId, LeaveRequestCreate body) {
        AppUser user = users.findById(userId).orElseThrow();
        if (user.getRole() == Role.HR) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Le service RH ne peut pas soumettre de demande");
        }
        if (body.endDate().isBefore(body.startDate())) {
            throw badRequest("La date de fin précède la date de début");
        }
        LeaveType type = types.findById(body.typeCode())
                .orElseThrow(() -> badRequest("Type de congé inconnu"));
        if (isWeekend(body.startDate()) && isWeekend(body.endDate())) {
            throw badRequest("Le début et la fin tombent un week-end");
        }
        int days = workingDays.countWorkingDays(body.startDate(), body.endDate());
        if (days == 0) {
            throw badRequest("Aucun jour ouvré dans cette période");
        }

        var active = requests.findActiveByUserIdOverlapping(userId, body.startDate(), body.endDate())
                .stream().map(a -> new DateRange(a.getStartDate(), a.getEndDate())).toList();

        var violations = ruleChecker.check(new RequestContext(toPolicy(type),
                body.startDate(), body.endDate(), days, LocalDate.now(clock),
                userId, user.getPaidLeaveBalance(),
                body.justificationProvided(), body.justificationRef(), active));
        var blocking = violations.stream()
                .filter(v -> v.severity() == Severity.BLOCKING).toList();

        LeaveRequest r = new LeaveRequest();
        r.setUser(user);
        r.setTypeCode(type.getCode());
        r.setStartDate(body.startDate());
        r.setEndDate(body.endDate());
        r.setWorkingDays(days);
        r.setSubmittedAt(LocalDateTime.now(clock));
        r.setJustificationProvided(body.justificationProvided());
        r.setJustificationRef(body.justificationRef());
        r.setStatus(blocking.isEmpty() ? RequestStatus.PENDING : RequestStatus.REJECTED);
        if (!blocking.isEmpty()) {
            r.setRejectionRule(blocking.get(0).code().name());
        }
        r = requests.save(r);

        audit.record(userId, "CREATE", "LEAVE_REQUEST", r.getId(), userId,
                Map.of("status", r.getStatus().name(), "type", r.getTypeCode()));

        if (blocking.isEmpty()) {
            notifications.requestReceived(r);
            return new SubmitResult(LeaveRequestDto.from(r), null);
        }

        for (var v : blocking) {
            conflicts.save(new ConflictLog(r.getId(), v.code().name(), v.message(),
                    LocalDateTime.now(clock)));
        }
        var list = blocking.stream()
                .map(v -> new ViolationDto(v.code().name(), v.message())).toList();
        return new SubmitResult(null, new RuleViolationError(
                list.get(0).rule(), list.get(0).message(), r.getId(), list));
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static boolean isWeekend(LocalDate d) {
        return d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY;
    }

    private static LeaveTypePolicy toPolicy(LeaveType t) {
        return new LeaveTypePolicy(t.getCode(), t.isDeductsBalance(), t.isRequiresJustification(),
                t.getNoticeDays(), t.getMaxConsecutiveWorkingDays(), t.isConfidential());
    }
}