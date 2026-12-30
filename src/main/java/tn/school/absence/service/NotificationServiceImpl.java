package tn.school.absence.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.LeaveRequest;
import tn.school.absence.entity.RequestStatus;
import tn.school.absence.entity.Role;
import tn.school.absence.repository.UserRepository;

/**
 * Writes the in-app notification and the outgoing mail in the CALLER's transaction
 * (outbox pattern): nothing is sent here, {@link EmailOutboxWorker} sends later.
 * The justification reference is never put in a payload or a mail.
 */
@Service
public class NotificationServiceImpl implements NotificationService {

    static final String REQUEST_RECEIVED = "REQUEST_RECEIVED";
    static final String DECISION_MADE = "DECISION_MADE";
    static final String REQUEST_CANCELLED = "REQUEST_CANCELLED";

    private static final DateTimeFormatter FRENCH_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Map<String, String> TYPE_LABELS = Map.of(
            "PAID", "Congé payé",
            "UNPAID", "Congé sans solde",
            "SICK", "Maladie",
            "BIRTH", "Naissance",
            "BEREAVEMENT", "Décès");

    private final JdbcTemplate jdbc;
    private final UserRepository users;
    private final ObjectMapper mapper;
    private final Clock clock;

    public NotificationServiceImpl(JdbcTemplate jdbc, UserRepository users, ObjectMapper mapper, Clock clock) {
        this.jdbc = jdbc;
        this.users = users;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    public void requestReceived(LeaveRequest request) {
        AppUser requester = request.getUser();
        String subject = "Nouvelle demande : " + requester.getFullName();
        String body = requester.getFullName() + " demande : " + describe(request) + ".\n"
                + "Ouvrez l'application pour la valider ou la refuser.";
        for (AppUser approver : approversOf(requester)) {
            notify(approver, REQUEST_RECEIVED, payload(request, false), subject, body);
        }
    }

    @Override
    public void decisionMade(LeaveRequest request) {
        boolean approved = request.getStatus() == RequestStatus.APPROVED;
        String subject = approved ? "Demande approuvée" : "Demande refusée";
        String body = "Votre demande (" + describe(request) + ") a été "
                + (approved ? "approuvée" : "refusée") + ".";
        if (!approved && request.getDecisionComment() != null) {
            body += "\nCommentaire : " + request.getDecisionComment();
        }
        notify(request.getUser(), DECISION_MADE, payload(request, true), subject, body);
    }

    @Override
    public void requestCancelled(LeaveRequest request) {
        AppUser requester = request.getUser();
        AppUser actor = request.getDecidedBy();
        List<AppUser> recipients = new ArrayList<>(approversOf(requester));
        // HR may cancel for the employee: then the employee must hear about it too.
        if (actor != null && !Objects.equals(actor.getId(), requester.getId())) {
            recipients.add(requester);
        }
        String subject = "Demande annulée : " + requester.getFullName();
        String body = "La demande de " + requester.getFullName() + " (" + describe(request) + ") a été annulée.";
        for (AppUser recipient : recipients) {
            if (actor != null && Objects.equals(actor.getId(), recipient.getId())) continue;
            notify(recipient, REQUEST_CANCELLED, payload(request, true), subject, body);
        }
    }

    // Who decides on this person's requests: the active team manager, or HR for a manager.
    private List<AppUser> approversOf(AppUser requester) {
        if (requester.getRole() == Role.EMPLOYEE && requester.getTeamId() != null) {
            List<AppUser> managers = users.findByTeamId(requester.getTeamId()).stream()
                    .filter(u -> u.getRole() == Role.MANAGER && u.isActive())
                    .toList();
            if (!managers.isEmpty()) return managers;
        }
        return users.findByRoleAndActiveTrue(Role.HR);
    }

    private Map<String, Object> payload(LeaveRequest request, boolean withStatus) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("requestId", request.getId());
        payload.put("employeeName", request.getUser().getFullName());
        payload.put("typeCode", request.getTypeCode());
        payload.put("startDate", request.getStartDate().toString());
        payload.put("endDate", request.getEndDate().toString());
        if (withStatus) {
            payload.put("status", request.getStatus().name());
            if (request.getDecisionComment() != null) payload.put("comment", request.getDecisionComment());
        }
        return payload;
    }

    private String describe(LeaveRequest request) {
        return TYPE_LABELS.getOrDefault(request.getTypeCode(), request.getTypeCode())
                + " du " + request.getStartDate().format(FRENCH_DATE)
                + " au " + request.getEndDate().format(FRENCH_DATE)
                + " (" + request.getWorkingDays() + " jours ouvrés)";
    }

    private void notify(AppUser recipient, String type, Map<String, Object> payload, String subject, String body) {
        LocalDateTime now = LocalDateTime.now(clock);
        jdbc.update("INSERT INTO notifications (user_id, type, payload, created_at) VALUES (?, ?, ?, ?)",
                recipient.getId(), type, toJson(payload), now);
        jdbc.update("""
                INSERT INTO email_outbox (to_address, subject, body, status, attempts, created_at)
                VALUES (?, ?, ?, 'PENDING', 0, ?)
                """, recipient.getEmail(), subject, body, now);
    }

    private String toJson(Map<String, Object> payload) {
        try {
            return mapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
