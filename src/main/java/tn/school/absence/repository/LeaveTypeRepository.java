package tn.school.absence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.school.absence.entity.LeaveType;

public interface LeaveTypeRepository extends JpaRepository<LeaveType, String> {
}