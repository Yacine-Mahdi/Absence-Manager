package tn.school.absence.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.school.absence.entity.AbsenceDay;
import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.LeaveRequest;
import tn.school.absence.entity.LeaveType;
import tn.school.absence.entity.RequestStatus;
import tn.school.absence.entity.Role;
import tn.school.absence.entity.Team;
import tn.school.absence.repository.AbsenceDayRepository;
import tn.school.absence.repository.LeaveRequestRepository;
import tn.school.absence.repository.LeaveTypeRepository;
import tn.school.absence.repository.TeamRepository;
import tn.school.absence.repository.UserRepository;
import tn.school.absence.web.dto.InboxItemDto;
import tn.school.absence.web.dto.LeaveRequestDto;
import tn.school.absence.web.dto.LeaveTypeDto;
import tn.school.absence.web.dto.TeamAbsenceDto;

@Service
@Transactional(readOnly = true)
public class LeaveRequestReadService {

    private final LeaveRequestRepository requests;
    private final LeaveTypeRepository leaveTypes;
    private final AbsenceDayRepository absenceDays;
    private final TeamRepository teams;
    private final UserRepository users;
    private final LeaveRequestMapper requestMapper;
    private final TeamAbsenceMapper absenceMapper;
    private final CoverageAlertService coverageAlerts;

    public LeaveRequestReadService(
            LeaveRequestRepository requests,
            LeaveTypeRepository leaveTypes,
            AbsenceDayRepository absenceDays,
            TeamRepository teams,
            UserRepository users,
            LeaveRequestMapper requestMapper,
            TeamAbsenceMapper absenceMapper,
            CoverageAlertService coverageAlerts
    ) {
        this.requests = requests;
        this.leaveTypes = leaveTypes;
        this.absenceDays = absenceDays;
        this.teams = teams;
        this.users = users;
        this.requestMapper = requestMapper;
        this.absenceMapper = absenceMapper;
        this.coverageAlerts = coverageAlerts;
    }

    public List<LeaveTypeDto> leaveTypes() {
        return leaveTypes.findAll().stream()
                .sorted(Comparator.comparing(LeaveType::getCode))
                .map(t -> new LeaveTypeDto(
                        t.getCode(),
                        t.isDeductsBalance(),
                        t.isRequiresJustification(),
                        t.getNoticeDays(),
                        t.getMaxConsecutiveWorkingDays(),
                        t.isConfidential()
                ))
                .toList();
    }

    public List<LeaveRequestDto> myRequests(AppUser viewer, RequestStatus status) {
        List<LeaveRequest> rows = status == null
                ? requests.findByUserIdOrderBySubmittedAtDesc(viewer.getId())
                : requests.findByUserIdOrderBySubmittedAtDesc(viewer.getId()).stream()
                        .filter(r -> r.getStatus() == status)
                        .toList();
        return rows.stream()
                .map(r -> requestMapper.toDto(r, viewer, r.getUser(), nameOf(r.getDecidedBy())))
                .toList();
    }

    public LeaveRequestDto get(Long id, AppUser viewer) {
        LeaveRequest request = requests.findById(id).orElseThrow(this::notFound);
        AppUser requester = request.getUser();
        if (!canView(request, requester, viewer)) {
            throw notFound();
        }
        return requestMapper.toDto(request, viewer, requester, nameOf(request.getDecidedBy()));
    }

    public List<InboxItemDto> inbox(AppUser viewer, RequestStatus status) {
        RequestStatus effective = status == null ? RequestStatus.PENDING : status;
        List<LeaveRequest> rows;
        if (viewer.getRole() == Role.HR) {
            rows = new ArrayList<>();
            for (Team team : teams.findAll()) {
                rows.addAll(requests.findByTeamAndStatus(team.getId(), effective));
            }
        } else {
            if (viewer.getTeamId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Manager sans ?quipe");
            }
            rows = requests.findByTeamAndStatus(viewer.getTeamId(), effective);
        }
        if (viewer.getRole() == Role.MANAGER) {
            rows = rows.stream()
                    .filter(r -> !Objects.equals(r.getUser().getId(), viewer.getId()))
                    .toList();
        } else if (viewer.getRole() == Role.HR) {
            rows = rows.stream()
                    .filter(r -> r.getUser() != null && r.getUser().getRole() == Role.MANAGER)
                    .toList();
        }

        return rows.stream()
                .map(r -> new InboxItemDto(
                        requestMapper.toDto(r, viewer, r.getUser(), nameOf(r.getDecidedBy())),
                        coverageAlerts.alertsFor(r)
                ))
                .toList();
    }

    public List<TeamAbsenceDto> teamAbsences(
            AppUser viewer,
            Long requestedTeamId,
            LocalDate from,
            LocalDate to
    ) {
        if (from == null || to == null || to.isBefore(from) || ChronoUnit.DAYS.between(from, to) > 91) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La période doit être valide et ne pas dépasser 92 jours");
        }
        Long teamId = viewer.getRole() == Role.HR && requestedTeamId != null
                ? requestedTeamId
                : viewer.getTeamId();
        if (teamId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "?quipe introuvable");
        }

        List<AbsenceDay> days = absenceDays.findByTeamAndDayBetween(teamId, from, to);
        Map<Long, AppUser> usersById = usersById(days.stream().map(AbsenceDay::getUserId).toList());
        Map<String, LeaveType> types = leaveTypes.findAll().stream()
                .collect(Collectors.toMap(LeaveType::getCode, t -> t));

        return days.stream()
                .map(d -> absenceMapper.toDto(
                        d, types.get(d.getTypeCode()), viewer, usersById.get(d.getUserId())
                ))
                .toList();
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Demande introuvable");
    }

    private boolean canView(LeaveRequest request, AppUser requester, AppUser viewer) {
        if (viewer.getRole() == Role.HR) {
            return true;
        }
        if (viewer.getId() != null && viewer.getId().equals(requester.getId())) {
            return true;
        }
        return viewer.getRole() == Role.MANAGER
                && viewer.getTeamId() != null
                && Objects.equals(viewer.getTeamId(), requester.getTeamId());
    }

    private Map<Long, AppUser> usersById(List<Long> ids) {
        List<Long> distinct = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (distinct.isEmpty()) {
            return new HashMap<>();
        }
        return users.findAllById(distinct).stream()
                .collect(Collectors.toMap(AppUser::getId, u -> u));
    }

    private String nameOf(AppUser user) {
        return user == null ? null : user.getFullName();
    }
}
