
package tn.school.absence.service;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.Role;
import tn.school.absence.repository.TeamRepository;
import tn.school.absence.repository.UserRepository;
import tn.school.absence.web.dto.UserCreateRequest;
import tn.school.absence.web.dto.UserDto;
import tn.school.absence.web.dto.UserUpdateRequest;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public UserService(
            UserRepository userRepository,
            TeamRepository teamRepository,
            PasswordEncoder passwordEncoder,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.teamRepository = teamRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<UserDto> list(Long teamId) {
        List<AppUser> users = teamId == null
                ? userRepository.findAll()
                : userRepository.findByTeamId(teamId);

        return users.stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserDto get(Long id) {
        return toDto(findUser(id));
    }

    @Transactional
    public UserDto create(UserCreateRequest request) {
        String email = request.email().trim();

        if (userRepository.findByEmail(email).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cette adresse email est déjà utilisée"
            );
        }

        validateTeam(request.role(), request.teamId());
        validateSingleActiveManager(request.role(), request.teamId(), null);
        validateHireDate(request.hireDate());
        validatePasswordLength(request.password());

        AppUser user = new AppUser();

        user.setEmail(email);
        user.setFullName(request.fullName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setTeamId(request.teamId());
        user.setHireDate(request.hireDate());
        user.setPaidLeaveBalance(request.paidLeaveBalance());
        user.setActive(true);

        return toDto(userRepository.save(user));
    }

    @Transactional
    public UserDto update(Long id, UserUpdateRequest request) {
        AppUser user = findUser(id);

        String email = request.email().trim();

        userRepository.findByEmail(email).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Cette adresse email est déjà utilisée"
                );
            }
        });

        validateTeam(request.role(), request.teamId());
        validateSingleActiveManager(request.role(), request.teamId(), id);
        if (request.role() != Role.HR) {
            validateLastHr(user, "Impossible de retirer le rôle RH au dernier utilisateur RH actif");
        }
        validateHireDate(request.hireDate());

        user.setEmail(email);
        user.setFullName(request.fullName().trim());
        user.setRole(request.role());
        user.setTeamId(request.teamId());
        user.setHireDate(request.hireDate());
        user.setPaidLeaveBalance(request.paidLeaveBalance());

        if (request.password() != null && !request.password().isBlank()) {
            validatePasswordLength(request.password());
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }

        return toDto(user);
    }

    @Transactional
    public UserDto setActive(Long id, boolean active) {
        AppUser user = findUser(id);

        if (active) {
            validateSingleActiveManager(user.getRole(), user.getTeamId(), id);
        } else {
            validateLastHr(user, "Impossible de désactiver le dernier utilisateur RH actif");
        }

        user.setActive(active);
        return toDto(user);
    }

    @Transactional
    public void delete(Long id) {
        AppUser user = findUser(id);

        validateLastHr(user, "Impossible de supprimer le dernier utilisateur RH actif");

        try {
            userRepository.delete(user);
            userRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Impossible de supprimer cet utilisateur : des demandes de congé ou d'autres enregistrements le référencent encore"
            );
        }
    }

    private AppUser findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));
    }

    private void validateTeam(Role role, Long teamId) {
        if (role == Role.HR) {
            if (teamId != null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Les utilisateurs RH ne peuvent pas appartenir à une équipe"
                );
            }
            return;
        }

        if (teamId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Une équipe est requise pour les utilisateurs non-RH"
            );
        }

        if (!teamRepository.existsById(teamId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Équipe introuvable"
            );
        }
    }

    private void validateSingleActiveManager(Role role, Long teamId, Long excludedId) {
        if (role != Role.MANAGER || teamId == null) {
            return;
        }

        boolean alreadyHasManager = excludedId == null
                ? userRepository.existsByRoleAndTeamIdAndActiveTrue(Role.MANAGER, teamId)
                : userRepository.existsByRoleAndTeamIdAndActiveTrueAndIdNot(Role.MANAGER, teamId, excludedId);

        if (alreadyHasManager) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cette équipe dispose déjà d'un responsable actif"
            );
        }
    }

    private void validateLastHr(AppUser user, String message) {
        if (user.getRole() == Role.HR && user.isActive()
                && userRepository.countByRoleAndActive(Role.HR, true) <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, message);
        }
    }

    private void validateHireDate(LocalDate hireDate) {
        if (hireDate.isAfter(LocalDate.now(clock))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La date d'embauche ne peut pas être dans le futur"
            );
        }
    }

    private void validatePasswordLength(String password) {
        int byteLength = password.getBytes(StandardCharsets.UTF_8).length;

        if (byteLength > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le mot de passe ne doit pas dépasser 72 octets UTF-8"
            );
        }
    }

    private UserDto toDto(AppUser user) {
        int seniorityYears = Period.between(
                user.getHireDate(),
                LocalDate.now(clock)
        ).getYears();

        return new UserDto(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getTeamId(),
                user.getHireDate(),
                user.getPaidLeaveBalance(),
                user.isActive(),
                seniorityYears
        );
    }
}
