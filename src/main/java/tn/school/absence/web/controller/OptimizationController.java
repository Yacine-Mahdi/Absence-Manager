package tn.school.absence.web.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import tn.school.absence.repository.UserRepository;
import tn.school.absence.service.OptimizationService;
import tn.school.absence.web.dto.OptimizationRequest;
import tn.school.absence.web.dto.OptimizationResultDto;

@RestController
@RequestMapping("/api/manager/optimization")
public class OptimizationController {
    private final OptimizationService service;
    private final UserRepository users;

    public OptimizationController(OptimizationService service, UserRepository users) {
        this.service = service;
        this.users = users;
    }

    @PostMapping
    public OptimizationResultDto run(@Valid @RequestBody OptimizationRequest body, Authentication auth) {
        return service.run(actorId(auth), body);
    }

    @PostMapping("/{runId}/apply")
    public OptimizationResultDto apply(@PathVariable Long runId, Authentication auth) {
        return service.apply(actorId(auth), runId);
    }

    private Long actorId(Authentication auth) {
        return users.findByEmail(auth.getName()).orElseThrow().getId();
    }
}
