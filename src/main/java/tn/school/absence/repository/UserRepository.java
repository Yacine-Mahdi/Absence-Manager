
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

    boolean existsByRoleAndTeamIdAndActiveTrue(Role role, Long teamId);

    boolean existsByRoleAndTeamIdAndActiveTrueAndIdNot(Role role, Long teamId, Long id);
}
