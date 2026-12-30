
package tn.school.absence.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.Role;

public interface UserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByEmail(String email);

    List<AppUser> findByTeamId(Long teamId);

    long countByRoleAndActive(Role role, boolean active);

    List<AppUser> findByRoleAndActiveTrue(Role role);

    boolean existsByRoleAndTeamIdAndActiveTrue(Role role, Long teamId);

    boolean existsByRoleAndTeamIdAndActiveTrueAndIdNot(Role role, Long teamId, Long id);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from AppUser u where u.id = :id")
    Optional<AppUser> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") Long id);
}
