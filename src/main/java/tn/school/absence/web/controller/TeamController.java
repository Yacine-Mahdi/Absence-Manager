package tn.school.absence.web.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.school.absence.service.TeamService;
import tn.school.absence.web.dto.TeamDto;
import tn.school.absence.web.dto.TeamRequest;

/** First vertical slice. Copy this pattern for users and holidays. HR only (see SecurityConfig). */
@RestController
@RequestMapping("/api/hr/teams")
public class TeamController {

    private final TeamService service;

    public TeamController(TeamService service) {
        this.service = service;
    }

    @GetMapping
    public List<TeamDto> list() { return service.list(); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public TeamDto create(@Valid @RequestBody TeamRequest r) { return service.create(r); }

    @PutMapping("/{id}")
    public TeamDto update(@PathVariable Long id, @Valid @RequestBody TeamRequest r) { return service.update(id, r); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.delete(id); }
}
