package tn.school.absence.web.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import tn.school.absence.repository.UserRepository;
import tn.school.absence.service.DecisionResult;
import tn.school.absence.service.RequestDecisionService;
import tn.school.absence.web.dto.ApproveRequest;
import tn.school.absence.web.dto.RejectRequest;

@RestController
@RequestMapping("/api/manager/requests")
public class ManagerRequestController {
    private final RequestDecisionService service;
    private final UserRepository users;

    public ManagerRequestController(RequestDecisionService service, UserRepository users) {
        this.service = service;
        this.users = users;
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<Object> approve(@PathVariable Long id,
            @RequestBody ApproveRequest body, Authentication auth) {
        return respond(service.approve(actorId(auth), id, body.coverageConfirmed()));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<Object> reject(@PathVariable Long id,
            @Valid @RequestBody RejectRequest body, Authentication auth) {
        return respond(service.reject(actorId(auth), id, body.comment()));
    }

    private Long actorId(Authentication auth) {
        return users.findByEmail(auth.getName()).orElseThrow().getId();
    }

    private ResponseEntity<Object> respond(DecisionResult result) {
        return ResponseEntity.status(result.status()).body(result.body());
    }
}