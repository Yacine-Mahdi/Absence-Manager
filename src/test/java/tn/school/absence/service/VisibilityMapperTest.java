package tn.school.absence.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import tn.school.absence.entity.AbsenceDay;
import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.LeaveRequest;
import tn.school.absence.entity.LeaveType;
import tn.school.absence.entity.RequestStatus;
import tn.school.absence.entity.Role;
import tn.school.absence.web.dto.LeaveRequestDto;
import tn.school.absence.web.dto.TeamAbsenceDto;

class VisibilityMapperTest {

    private final LeaveRequestMapper requestMapper = new LeaveRequestMapper();
    private final TeamAbsenceMapper absenceMapper = new TeamAbsenceMapper();

    private AppUser user(Long id, String email, String fullName, Role role, Long teamId) {
        AppUser user = new AppUser();
        ReflectionTestUtils.setField(user, "id", id);
        user.setEmail(email);
        user.setFullName(fullName);
        user.setRole(role);
        user.setTeamId(teamId);
        return user;
    }

    private LeaveRequest request(AppUser requester) {
        LeaveRequest request = new LeaveRequest();
        ReflectionTestUtils.setField(request, "id", 7L);
        request.setUser(requester);
        request.setTypeCode("SICK");
        request.setStartDate(LocalDate.of(2027, 5, 10));
        request.setEndDate(LocalDate.of(2027, 5, 11));
        request.setWorkingDays(2);
        request.setStatus(RequestStatus.PENDING);
        request.setSubmittedAt(LocalDateTime.of(2027, 5, 9, 9, 0));
        request.setJustificationProvided(true);
        request.setJustificationRef("DOC-123");
        return request;
    }

    @Test
    void colleagueCannotSeeJustificationRef() {
        AppUser requester = user(2L, "lea@company.tn", "Léa", Role.EMPLOYEE, 3L);
        AppUser colleague = user(5L, "tom@company.tn", "Tom", Role.EMPLOYEE, 3L);

        LeaveRequestDto dto = requestMapper.toDto(request(requester), colleague, requester, null);

        assertNull(dto.justificationRef());
        assertEquals("Léa", dto.userFullName());
        assertEquals("SICK", dto.typeCode());
    }

    @Test
    void requesterManagerAndHrSeeJustificationRef() {
        AppUser requester = user(2L, "lea@company.tn", "Léa", Role.EMPLOYEE, 3L);
        LeaveRequest request = request(requester);

        assertEquals("DOC-123",
                requestMapper.toDto(request, requester, requester, null).justificationRef());
        assertEquals("DOC-123",
                requestMapper.toDto(request, user(4L, "nadia@company.tn", "Nadia", Role.MANAGER, 3L), requester, null)
                        .justificationRef());
        assertEquals("DOC-123",
                requestMapper.toDto(request, user(1L, "omar@company.tn", "Omar", Role.HR, null), requester, "Omar")
                        .justificationRef());
    }

    @Test
    void managerOfOtherTeamCannotSeeJustificationRef() {
        AppUser requester = user(2L, "lea@company.tn", "Léa", Role.EMPLOYEE, 3L);
        AppUser otherManager = user(8L, "other@company.tn", "Autre", Role.MANAGER, 4L);

        assertNull(requestMapper.toDto(request(requester), otherManager, requester, null).justificationRef());
    }

    @Test
    void confidentialTypeHiddenFromColleaguesAndShownToManagerAndHr() {
        AbsenceDay absence = new AbsenceDay(
                new AbsenceDay.Key(7L, LocalDate.of(2027, 5, 10)),
                2L, 3L, "MEDICAL"
        );
        LeaveType confidential = new LeaveType();
        ReflectionTestUtils.setField(confidential, "code", "MEDICAL");
        ReflectionTestUtils.setField(confidential, "confidential", true);
        AppUser requester = user(2L, "lea@company.tn", "Léa", Role.EMPLOYEE, 3L);
        AppUser colleague = user(5L, "tom@company.tn", "Tom", Role.EMPLOYEE, 3L);
        AppUser manager = user(4L, "nadia@company.tn", "Nadia", Role.MANAGER, 3L);
        AppUser hr = user(1L, "omar@company.tn", "Omar", Role.HR, null);

        TeamAbsenceDto forColleague = absenceMapper.toDto(absence, confidential, colleague, requester);
        assertEquals("ABSENT", forColleague.typeCode());
        assertEquals("Léa", forColleague.userFullName());
        assertEquals(RequestStatus.APPROVED, forColleague.status());

        assertEquals("MEDICAL", absenceMapper.toDto(absence, confidential, manager, requester).typeCode());
        assertEquals("MEDICAL", absenceMapper.toDto(absence, confidential, hr, requester).typeCode());
        assertEquals("MEDICAL", absenceMapper.toDto(absence, confidential, requester, requester).typeCode());
    }

    @Test
    void nonConfidentialTypeStaysVisibleToColleagues() {
        AbsenceDay absence = new AbsenceDay(
                new AbsenceDay.Key(7L, LocalDate.of(2027, 5, 10)),
                2L, 3L, "PAID"
        );
        LeaveType paid = new LeaveType();
        ReflectionTestUtils.setField(paid, "code", "PAID");
        ReflectionTestUtils.setField(paid, "confidential", false);

        TeamAbsenceDto dto = absenceMapper.toDto(
                absence, paid,
                user(5L, "tom@company.tn", "Tom", Role.EMPLOYEE, 3L),
                user(2L, "lea@company.tn", "Léa", Role.EMPLOYEE, 3L)
        );

        assertEquals("PAID", dto.typeCode());
    }
}
