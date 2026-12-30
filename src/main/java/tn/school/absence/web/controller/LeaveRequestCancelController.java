package tn.school.absence.web.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import tn.school.absence.entity.AppUser;
import tn.school.absence.repository.UserRepository;
import tn.school.absence.service.LeaveRequestCancelService;
import tn.school.absence.web.dto.LeaveRequestDto;

@RestController
@RequestMapping("/api/requests")
public class LeaveRequestCancelController {

    private final LeaveRequestCancelService service;
    private final UserRepository users;

    public LeaveRequestCancelController(LeaveRequestCancelService service, UserRepository users) {
        this.service = service;
        this.users = users;
    }

    @PostMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.OK)
    public LeaveRequestDto cancel(@PathVariable Long id, Authentication auth) {
        AppUser actor = users.findByEmail(auth.getName()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Non authentifié"));
        return service.cancel(id, actor);
    }
}
