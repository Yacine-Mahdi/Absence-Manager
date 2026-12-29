
package tn.school.absence.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.Role;
import tn.school.absence.repository.TeamRepository;
import tn.school.absence.repository.UserRepository;
import tn.school.absence.web.dto.UserCreateRequest;
import tn.school.absence.web.dto.UserDto;
import tn.school.absence.web.dto.UserUpdateRequest;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private TeamRepository teamRepository;

    private PasswordEncoder passwordEncoder;

    private Clock clock;

    private UserService userService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();

        clock = Clock.fixed(
                Instant.parse("2026-11-13T10:00:00Z"),
                ZoneId.of("Africa/Tunis")
        );

        userService = new UserService(
                userRepository,
                teamRepository,
                passwordEncoder,
                clock
        );
    }

    @Test
    void createShouldStoreBCryptHashAndReturnSafeDto() {
        UserCreateRequest request = new UserCreateRequest(
                "hr@example.com",
                "HR User",
                "Password123",
                Role.HR,
                null,
                LocalDate.of(2020, 11, 12),
                new BigDecimal("20.0")
        );

        when(userRepository.findByEmail("hr@example.com"))
                .thenReturn(Optional.empty());

        when(userRepository.save(any(AppUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserDto result = userService.create(request);

        var savedUser = org.mockito.ArgumentCaptor.forClass(AppUser.class);
        verify(userRepository).save(savedUser.capture());

        String storedHash = savedUser.getValue().getPasswordHash();

        assertNotEquals("Password123", storedHash);
        assertTrue(passwordEncoder.matches("Password123", storedHash));
        assertEquals("hr@example.com", result.email());
        assertEquals(6, result.seniorityYears());

        assertFalse(
                Arrays.stream(UserDto.class.getRecordComponents())
                        .anyMatch(component ->
                                component.getName().toLowerCase().contains("password")
                        )
        );
    }

    @Test
    void createShouldAcceptPasswordOfExactly72Bytes() {
        String password = "a".repeat(72);

        UserCreateRequest request = new UserCreateRequest(
                "boundary@example.com",
                "Boundary User",
                password,
                Role.HR,
                null,
                LocalDate.of(2020, 11, 12),
                new BigDecimal("20.0")
        );

        when(userRepository.findByEmail("boundary@example.com"))
                .thenReturn(Optional.empty());

        when(userRepository.save(any(AppUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserDto result = userService.create(request);

        verify(userRepository).save(any(AppUser.class));
        assertEquals("boundary@example.com", result.email());
    }

    @Test
    void createShouldRejectPasswordOver72Bytes() {
        String password = "a".repeat(73);

        UserCreateRequest request = new UserCreateRequest(
                "long@example.com",
                "Long Password User",
                password,
                Role.HR,
                null,
                LocalDate.of(2020, 11, 12),
                new BigDecimal("20.0")
        );

        when(userRepository.findByEmail("long@example.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.create(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST.value(), exception.getStatusCode().value());
        verify(userRepository, never()).save(any(AppUser.class));
    }

    @Test
    void createShouldRejectMultibytePasswordOver72Bytes() {
        // Each "é" uses 2 bytes in UTF-8: 37 characters = 74 bytes.
        String password = "é".repeat(37);

        UserCreateRequest request = new UserCreateRequest(
                "unicode@example.com",
                "Unicode User",
                password,
                Role.HR,
                null,
                LocalDate.of(2020, 11, 12),
                new BigDecimal("20.0")
        );

        when(userRepository.findByEmail("unicode@example.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.create(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST.value(), exception.getStatusCode().value());
        verify(userRepository, never()).save(any(AppUser.class));
    }

    @Test
    void createShouldRejectDuplicateEmail() {
        UserCreateRequest request = new UserCreateRequest(
                "hr@example.com",
                "HR User",
                "Password123",
                Role.HR,
                null,
                LocalDate.of(2020, 11, 12),
                new BigDecimal("20.0")
        );

        when(userRepository.findByEmail("hr@example.com"))
                .thenReturn(Optional.of(existingUser()));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.create(request)
        );

        assertEquals(409, exception.getStatusCode().value());
        verify(userRepository, never()).save(any(AppUser.class));
    }

    @Test
    void createShouldRejectFutureHireDate() {
        UserCreateRequest request = new UserCreateRequest(
                "future@example.com",
                "Future User",
                "Password123",
                Role.HR,
                null,
                LocalDate.of(2026, 11, 14),
                new BigDecimal("20.0")
        );

        when(userRepository.findByEmail("future@example.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.create(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST.value(), exception.getStatusCode().value());
        verify(userRepository, never()).save(any(AppUser.class));
    }

    @Test
    void createShouldRejectNonHRUserWithoutTeam() {
        UserCreateRequest request = new UserCreateRequest(
                "employee@example.com",
                "Employee User",
                "Password123",
                Role.EMPLOYEE,
                null,
                LocalDate.of(2020, 11, 12),
                new BigDecimal("20.0")
        );

        when(userRepository.findByEmail("employee@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> userService.create(request)
        );

        verify(userRepository, never()).save(any(AppUser.class));
    }

    @Test
    void getShouldCalculateSeniorityUsingInjectedClock() {
        AppUser user = existingUser();

        when(userRepository.findById(7L))
                .thenReturn(Optional.of(user));

        UserDto result = userService.get(7L);

        assertEquals(6, result.seniorityYears());
    }

    @Test
    void getShouldReturn404WhenUserDoesNotExist() {
        when(userRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.get(99L)
        );

        assertEquals(404, exception.getStatusCode().value());
    }

    @Test
    void updateShouldKeepExistingPasswordWhenNewPasswordIsBlank() {
        AppUser user = existingUser();

        String oldHash = user.getPasswordHash();

        UserUpdateRequest request = new UserUpdateRequest(
                "employee@example.com",
                "Updated Employee",
                "   ",
                Role.EMPLOYEE,
                1L,
                LocalDate.of(2020, 11, 12),
                new BigDecimal("25.0")
        );

        when(userRepository.findById(7L))
                .thenReturn(Optional.of(user));

        when(teamRepository.existsById(1L))
                .thenReturn(true);

        UserDto result = userService.update(7L, request);

        assertEquals(oldHash, user.getPasswordHash());
        assertEquals("Updated Employee", result.fullName());
    }

    @Test
    void updateShouldRejectFutureHireDate() {
        AppUser user = existingUser();

        UserUpdateRequest request = new UserUpdateRequest(
                "updated@example.com",
                "Updated Employee",
                "",
                Role.HR,
                null,
                LocalDate.of(2026, 11, 14),
                new BigDecimal("20.0")
        );

        when(userRepository.findById(7L))
                .thenReturn(Optional.of(user));

        when(userRepository.findByEmail("updated@example.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.update(7L, request)
        );

        assertEquals(HttpStatus.BAD_REQUEST.value(), exception.getStatusCode().value());
        assertEquals(LocalDate.of(2020, 11, 12), user.getHireDate());
    }

    @Test
    void updateShouldRejectPasswordOver72Bytes() {
        AppUser user = existingUser();

        UserUpdateRequest request = new UserUpdateRequest(
                "employee@example.com",
                "Updated Employee",
                "a".repeat(73),
                Role.EMPLOYEE,
                1L,
                LocalDate.of(2020, 11, 12),
                new BigDecimal("25.0")
        );

        when(userRepository.findById(7L))
                .thenReturn(Optional.of(user));

        when(teamRepository.existsById(1L))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.update(7L, request)
        );

        assertEquals(HttpStatus.BAD_REQUEST.value(), exception.getStatusCode().value());
    }

    @Test
    void deleteShouldReturnConflictWhenUserIsStillReferenced() {
        when(userRepository.findById(7L))
                .thenReturn(Optional.of(existingUser()));

        doThrow(new DataIntegrityViolationException("Foreign key constraint"))
                .when(userRepository).flush();

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.delete(7L)
        );

        assertEquals(HttpStatus.CONFLICT.value(), exception.getStatusCode().value());
    }

    @Test
    void createShouldRejectSecondActiveManagerInTeam() {
        UserCreateRequest request = managerCreateRequest();

        when(userRepository.findByEmail("manager@example.com"))
                .thenReturn(Optional.empty());
        when(teamRepository.existsById(1L))
                .thenReturn(true);
        when(userRepository.existsByRoleAndTeamIdAndActiveTrue(Role.MANAGER, 1L))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.create(request)
        );

        assertEquals(HttpStatus.CONFLICT.value(), exception.getStatusCode().value());
        assertTrue(exception.getReason().contains("responsable actif"));
        verify(userRepository, never()).save(any(AppUser.class));
    }

    @Test
    void createShouldAllowManagerWhenExistingManagerIsInactive() {
        UserCreateRequest request = managerCreateRequest();

        when(userRepository.findByEmail("manager@example.com"))
                .thenReturn(Optional.empty());
        when(teamRepository.existsById(1L))
                .thenReturn(true);
        when(userRepository.existsByRoleAndTeamIdAndActiveTrue(Role.MANAGER, 1L))
                .thenReturn(false);
        when(userRepository.save(any(AppUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserDto result = userService.create(request);

        assertEquals(Role.MANAGER, result.role());
        verify(userRepository).save(any(AppUser.class));
    }

    @Test
    void updateShouldRejectSecondActiveManagerInTeam() {
        UserUpdateRequest request = managerUpdateRequest();

        when(userRepository.findById(7L))
                .thenReturn(Optional.of(existingUser()));
        when(teamRepository.existsById(1L))
                .thenReturn(true);
        when(userRepository.existsByRoleAndTeamIdAndActiveTrueAndIdNot(Role.MANAGER, 1L, 7L))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.update(7L, request)
        );

        assertEquals(HttpStatus.CONFLICT.value(), exception.getStatusCode().value());
        assertTrue(exception.getReason().contains("responsable actif"));
    }

    @Test
    void updateShouldAllowPromotingManagerWhenTeamHasNoOtherActiveManager() {
        UserUpdateRequest request = managerUpdateRequest();

        when(userRepository.findById(7L))
                .thenReturn(Optional.of(existingUser()));
        when(teamRepository.existsById(1L))
                .thenReturn(true);
        when(userRepository.existsByRoleAndTeamIdAndActiveTrueAndIdNot(Role.MANAGER, 1L, 7L))
                .thenReturn(false);

        UserDto result = userService.update(7L, request);

        assertEquals(Role.MANAGER, result.role());
    }

    @Test
    void setActiveShouldRejectDeactivatingLastActiveHr() {
        when(userRepository.findById(8L))
                .thenReturn(Optional.of(hrUser()));
        when(userRepository.countByRoleAndActive(Role.HR, true))
                .thenReturn(1L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.setActive(8L, false)
        );

        assertEquals(HttpStatus.CONFLICT.value(), exception.getStatusCode().value());
        assertTrue(exception.getReason().contains("dernier utilisateur RH actif"));
    }

    @Test
    void setActiveShouldAllowDeactivatingHrWhenAnotherActiveHrExists() {
        when(userRepository.findById(8L))
                .thenReturn(Optional.of(hrUser()));
        when(userRepository.countByRoleAndActive(Role.HR, true))
                .thenReturn(2L);

        UserDto result = userService.setActive(8L, false);

        assertFalse(result.active());
    }

    @Test
    void setActiveShouldRejectReactivatingManagerWhenTeamAlreadyHasActiveManager() {
        AppUser inactiveManager = hrUser();
        inactiveManager.setRole(Role.MANAGER);
        inactiveManager.setTeamId(1L);
        inactiveManager.setActive(false);

        when(userRepository.findById(9L))
                .thenReturn(Optional.of(inactiveManager));
        when(userRepository.existsByRoleAndTeamIdAndActiveTrueAndIdNot(Role.MANAGER, 1L, 9L))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.setActive(9L, true)
        );

        assertEquals(HttpStatus.CONFLICT.value(), exception.getStatusCode().value());
        assertTrue(exception.getReason().contains("responsable actif"));
    }

    @Test
    void setActiveShouldToggleActive() {
        when(userRepository.findById(7L))
                .thenReturn(Optional.of(existingUser()));

        UserDto result = userService.setActive(7L, false);

        assertFalse(result.active());
    }

    @Test
    void deleteShouldRejectDeletingLastActiveHr() {
        when(userRepository.findById(8L))
                .thenReturn(Optional.of(hrUser()));
        when(userRepository.countByRoleAndActive(Role.HR, true))
                .thenReturn(1L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.delete(8L)
        );

        assertEquals(HttpStatus.CONFLICT.value(), exception.getStatusCode().value());
        verify(userRepository, never()).delete(any(AppUser.class));
    }

    @Test
    void updateShouldRejectDemotingLastActiveHr() {
        UserUpdateRequest request = new UserUpdateRequest(
                "hr@example.com",
                "HR User",
                "",
                Role.EMPLOYEE,
                1L,
                LocalDate.of(2020, 11, 12),
                new BigDecimal("20.0")
        );

        when(userRepository.findById(8L))
                .thenReturn(Optional.of(hrUser()));
        when(teamRepository.existsById(1L))
                .thenReturn(true);
        when(userRepository.countByRoleAndActive(Role.HR, true))
                .thenReturn(1L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.update(8L, request)
        );

        assertEquals(HttpStatus.CONFLICT.value(), exception.getStatusCode().value());
        assertTrue(exception.getReason().contains("rôle RH"));
    }

    @Test
    void deleteShouldReturnExplicitConflictMessageWhenRequestsExist() {
        when(userRepository.findById(7L))
                .thenReturn(Optional.of(existingUser()));
        doThrow(new DataIntegrityViolationException("Foreign key constraint"))
                .when(userRepository).flush();

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.delete(7L)
        );

        assertEquals(HttpStatus.CONFLICT.value(), exception.getStatusCode().value());
        assertTrue(exception.getReason().contains("demandes de congé"));
    }

    private AppUser hrUser() {
        AppUser user = new AppUser();

        user.setEmail("hr@example.com");
        user.setFullName("HR User");
        user.setPasswordHash("existing-password-hash");
        user.setRole(Role.HR);
        user.setTeamId(null);
        user.setHireDate(LocalDate.of(2020, 11, 12));
        user.setPaidLeaveBalance(new BigDecimal("20.0"));
        user.setActive(true);

        return user;
    }

    private UserCreateRequest managerCreateRequest() {
        return new UserCreateRequest(
                "manager@example.com",
                "Manager User",
                "Password123",
                Role.MANAGER,
                1L,
                LocalDate.of(2020, 11, 12),
                new BigDecimal("20.0")
        );
    }

    private UserUpdateRequest managerUpdateRequest() {
        return new UserUpdateRequest(
                "employee@example.com",
                "Employee User",
                "",
                Role.MANAGER,
                1L,
                LocalDate.of(2020, 11, 12),
                new BigDecimal("20.0")
        );
    }

    private AppUser existingUser() {
        AppUser user = new AppUser();

        user.setEmail("employee@example.com");
        user.setFullName("Employee User");
        user.setPasswordHash("existing-password-hash");
        user.setRole(Role.EMPLOYEE);
        user.setTeamId(1L);
        user.setHireDate(LocalDate.of(2020, 11, 12));
        user.setPaidLeaveBalance(new BigDecimal("20.0"));
        user.setActive(true);

        return user;
    }
}
