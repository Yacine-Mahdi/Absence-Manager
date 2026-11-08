package tn.school.absence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.school.absence.entity.Team;

public interface TeamRepository extends JpaRepository<Team, Long> {}
