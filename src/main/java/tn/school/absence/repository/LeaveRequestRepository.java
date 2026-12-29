package tn.school.absence.repository;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import tn.school.absence.entity.LeaveRequest;
import tn.school.absence.entity.RequestStatus;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    @EntityGraph(attributePaths = { "user", "decidedBy" })
    List<LeaveRequest> findByUserIdOrderBySubmittedAtDesc(Long userId);

    // Dates are inclusive: sharing one day is an overlap, consecutive ranges are
    // not.
    @Query("""
            select r from LeaveRequest r
            where r.user.id = :userId
              and r.status in (tn.school.absence.entity.RequestStatus.PENDING,
                               tn.school.absence.entity.RequestStatus.APPROVED)
              and r.startDate <= :end and r.endDate >= :start
            """)
    List<LeaveRequest> findActiveByUserIdOverlapping(@Param("userId") Long userId,
            @Param("start") LocalDate start, @Param("end") LocalDate end);

    @EntityGraph(attributePaths = { "user", "decidedBy" })
    @Query("""
            select r from LeaveRequest r
            where r.user.teamId = :teamId and r.status = :status
            order by r.submittedAt
            """)
    List<LeaveRequest> findByTeamAndStatus(@Param("teamId") Long teamId,
            @Param("status") RequestStatus status);

    // Locks the row until the transaction ends.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from LeaveRequest r where r.id = :id")
    Optional<LeaveRequest> findByIdForUpdate(@Param("id") Long id);
}