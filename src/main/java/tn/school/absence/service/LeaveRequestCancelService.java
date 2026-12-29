package tn.school.absence.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.LeaveRequest;
import tn.school.absence.entity.RequestStatus;
import tn.school.absence.entity.Role;
import tn.school.absence.repository.AbsenceDayRepository;
import tn.school.absence.repository.LeaveRequestRepository;
import tn.school.absence.web.dto.LeaveRequestDto;

@Service
public class LeaveRequestCancelService {

    private final LeaveRequestRepository requests;
    private final AbsenceDayRepository absenceDays;
    private final AuditService audit;
    private final NotificationService notifications;
    private final Clock clock;

    public LeaveRequestCancelService(
            LeaveRequestRepository requests,
            AbsenceDayRepository absenceDays,
            AuditService audit,
            NotificationService notifications,
            Clock clock
    ) {
        this.requests = requests;
        this.absenceDays = absenceDays;
        this.audit = audit;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Transactional
    public LeaveRequestDto cancel(Long id, AppUser actor) {
        LeaveRequest request = requests.findByIdForUpdate(id).orElseThrow(this::notFound);
        AppUser requester = request.getUser();
        if (requester == null) {
            throw notFound();
        }

        boolean requesterCancelling = actor.getId() != null && actor.getId().equals(requester.getId());
        boolean hrCancelling = actor.getRole() == Role.HR;
        if (!requesterCancelling && !hrCancelling) {
            throw notFound(); // do not leak existence
        }

        if (request.getStatus() == RequestStatus.REJECTED || request.getStatus() == RequestStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette demande est d?j? cl?tur?e");
        }
        if (request.getStatus() != RequestStatus.PENDING && request.getStatus() != RequestStatus.APPROVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Statut de demande invalide");
        }

        if (request.getStatus() == RequestStatus.APPROVED) {
            if (!request.getStartDate().isAfter(LocalDate.now(clock))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Impossible d'annuler une demande approuv?e d?j? commenc?e");
            }
            BigDecimal deducted = request.getBalanceDeductedDays() == null
                    ? BigDecimal.ZERO
                    : request.getBalanceDeductedDays();
            if (deducted.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal balance = requester.getPaidLeaveBalance() == null
                        ? BigDecimal.ZERO
                        : requester.getPaidLeaveBalance();
                requester.setPaidLeaveBalance(balance.add(deducted));
            }
            request.setBalanceDeductedDays(BigDecimal.ZERO);
            absenceDays.deleteByRequestId(id);
        }

        request.setStatus(RequestStatus.CANCELLED);
        request.setDecidedBy(actor);
        request.setDecidedAt(LocalDate.now(clock).atStartOfDay()); // keeps a decision timestamp; field reused for closure
        request.setDecisionComment(null);
        audit.recordCancel(actor.getId(), id, requester.getId());
        notifications.requestCancelled(request);

        return LeaveRequestDto.from(request);
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Demande introuvable");
    }
}
