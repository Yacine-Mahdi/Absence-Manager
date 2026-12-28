package tn.school.absence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.school.absence.entity.ConflictLog;

public interface ConflictLogRepository extends JpaRepository<ConflictLog, Long> {
}