package tn.school.absence.web.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.RequestStatus;
import tn.school.absence.repository.UserRepository;
import tn.school.absence.service.LeaveRequestReadService;
import tn.school.absence.web.dto.InboxItemDto;
import tn.school.absence.web.dto.LeaveRequestDto;
import tn.school.absence.web.dto.LeaveTypeDto;
import tn.school.absence.web.dto.TeamAbsenceDto;

@RestController
public class LeaveRequestReadController {

    private final LeaveRequestReadService service;
    private final UserRepository users;

    public LeaveRequestReadController(LeaveRequestReadService service, UserRepository users) {
        this.service = service;
        this.users = users;
    }

    @GetMapping("/api/leave-types")
    @ResponseStatus(HttpStatus.OK)
    public List<LeaveTypeDto> leaveTypes() {
        return service.leaveTypes();
    }

    @GetMapping("/api/requests/mine")
    @ResponseStatus(HttpStatus.OK)
    public List<LeaveRequestDto> myRequests(
            Authentication auth,
            @RequestParam(required = false) RequestStatus status
    ) {
        return service.myRequests(viewer(auth), status);
    }

    @GetMapping("/api/requests/{id}")
    @ResponseStatus(HttpStatus.OK)
    public LeaveRequestDto get(@PathVariable Long id, Authentication auth) {
        return service.get(id, viewer(auth));
    }

    @GetMapping("/api/manager/requests")
    @ResponseStatus(HttpStatus.OK)
    public List<InboxItemDto> inbox(
            Authentication auth,
            @RequestParam(required = false) RequestStatus status
    ) {
        return service.inbox(viewer(auth), status);
    }

    @GetMapping("/api/team/absences")
    @ResponseStatus(HttpStatus.OK)
    public List<TeamAbsenceDto> teamAbsences(
            Authentication auth,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long teamId
    ) {
        return service.teamAbsences(viewer(auth), teamId, from, to);
    }

    private AppUser viewer(Authentication auth) {
        return users.findByEmail(auth.getName()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Non authentifié"));
    }
}
