package tn.school.absence.repository;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import tn.school.absence.entity.AbsenceDay;

public interface AbsenceDayRepository extends JpaRepository<AbsenceDay, AbsenceDay.Key> {

    @Query("""
            select a from AbsenceDay a
            where a.teamId = :teamId and a.id.day between :from and :to
            order by a.id.day
            """)
    List<AbsenceDay> findByTeamAndDayBetween(@Param("teamId") Long teamId,
            @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select count(a) > 0 from AbsenceDay a
            where a.userId = :userId and a.id.day between :from and :to
            """)
    boolean existsForUserBetween(@Param("userId") Long userId,
            @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Modifying
    @Query("delete from AbsenceDay a where a.id.requestId = :requestId")
    void deleteByRequestId(@Param("requestId") Long requestId);
}