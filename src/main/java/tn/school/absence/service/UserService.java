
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
                    "Email already exists"
            );
        }

        validateTeam(request.role(), request.teamId());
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
                        "Email already exists"
                );
            }
        });

        validateTeam(request.role(), request.teamId());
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
    public void delete(Long id) {
        AppUser user = findUser(id);

        try {
            userRepository.delete(user);
            userRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete this user because related records still exist"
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
                        "HR users cannot belong to a team"
                );
            }
            return;
        }

        if (teamId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A team is required for non-HR users"
            );
        }

        if (!teamRepository.existsById(teamId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Team not found"
            );
        }
    }

    private void validateHireDate(LocalDate hireDate) {
        if (hireDate.isAfter(LocalDate.now(clock))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Hire date cannot be in the future"
            );
        }
    }

    private void validatePasswordLength(String password) {
        int byteLength = password.getBytes(StandardCharsets.UTF_8).length;

        if (byteLength > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must not exceed 72 UTF-8 bytes"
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
