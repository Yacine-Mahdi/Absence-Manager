package tn.school.absence.service;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.school.absence.entity.Team;
import tn.school.absence.repository.TeamRepository;
import tn.school.absence.web.dto.TeamDto;
import tn.school.absence.web.dto.TeamRequest;

@Service
public class TeamService {

    private final TeamRepository repo;

    public TeamService(TeamRepository repo) {
        this.repo = repo;
    }

    @Transactional(readOnly = true)
    public List<TeamDto> list() {
        return repo.findAll().stream().map(TeamService::toDto).toList();
    }

    @Transactional
    public TeamDto create(TeamRequest r) {
        Team t = new Team();
        apply(t, r);
        return toDto(repo.save(t));
    }

    @Transactional
    public TeamDto update(Long id, TeamRequest r) {
        Team t = find(id);
        apply(t, r);
        return toDto(t);   // dirty checking saves it at commit: a good thing to read about
    }

    @Transactional
    public void delete(Long id) {
        repo.delete(find(id));
    }

    private Team find(Long id) {
        return repo.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Team not found"));
    }

    private static void apply(Team t, TeamRequest r) {
        t.setName(r.name().trim());
        t.setMinStaff(r.minStaff());
    }

    private static TeamDto toDto(Team t) {
        return new TeamDto(t.getId(), t.getName(), t.getMinStaff());
    }
}
