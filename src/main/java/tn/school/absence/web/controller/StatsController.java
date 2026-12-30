package tn.school.absence.web.controller;

import java.time.YearMonth;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import tn.school.absence.repository.UserRepository;
import tn.school.absence.service.StatsService;
import tn.school.absence.web.dto.TeamStatsDto;

@RestController
@RequestMapping("/api/manager/stats")
public class StatsController {
    private final StatsService service;
    private final UserRepository users;

    public StatsController(StatsService service, UserRepository users) {
        this.service = service;
        this.users = users;
    }

    @GetMapping
    public TeamStatsDto monthly(@RequestParam YearMonth month, @RequestParam(required = false) Long teamId,
            Authentication auth) {
        return service.monthly(users.findByEmail(auth.getName()).orElseThrow().getId(), teamId, month);
    }
}
