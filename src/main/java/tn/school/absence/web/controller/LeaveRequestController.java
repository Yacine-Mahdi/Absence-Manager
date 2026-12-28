package tn.school.absence.web.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import tn.school.absence.repository.UserRepository;
import tn.school.absence.service.LeaveRequestService;
import tn.school.absence.web.dto.LeaveRequestCreate;

@RestController
@RequestMapping("/api/requests")
public class LeaveRequestController {
    private final LeaveRequestService service;
    private final UserRepository users;

    public LeaveRequestController(LeaveRequestService service, UserRepository users) {
        this.service = service;
        this.users = users;
    }

    @PostMapping
    public ResponseEntity<Object> submit(@Valid @RequestBody LeaveRequestCreate body,
            Authentication auth) {
        Long userId = users.findByEmail(auth.getName()).orElseThrow().getId();
        var result = service.submit(userId, body);
        return result.error() == null
                ? ResponseEntity.status(HttpStatus.CREATED).body(result.request())
                : ResponseEntity.unprocessableEntity().body(result.error());
    }
}