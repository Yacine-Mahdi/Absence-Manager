
package tn.school.absence.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import tn.school.absence.config.SecurityConfig;
import tn.school.absence.entity.Role;
import tn.school.absence.service.HolidayService;
import tn.school.absence.service.TeamService;
import tn.school.absence.service.UserService;
import tn.school.absence.web.controller.HolidayController;
import tn.school.absence.web.controller.TeamController;
import tn.school.absence.web.controller.UserController;
import tn.school.absence.web.dto.HolidayDto;
import tn.school.absence.web.dto.HolidayRequest;
import tn.school.absence.web.dto.TeamDto;
import tn.school.absence.web.dto.TeamRequest;
import tn.school.absence.web.dto.UserCreateRequest;
import tn.school.absence.web.dto.UserDto;

@WebMvcTest({
        TeamController.class,
        UserController.class,
        HolidayController.class
})
@Import({
        SecurityConfig.class,
        SecurityRulesTest.ManagerTestController.class
})
class SecurityRulesTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TeamService teamService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private HolidayService holidayService;

    @Test
    @WithMockUser(username = "lea@company.tn", roles = "EMPLOYEE")
    void hrPageReturnsForbiddenWithAccessDeniedPage() throws Exception {
        mockMvc.perform(get("/hr/teams.html"))
                .andExpect(status().isForbidden())
                .andExpect(forwardedUrl("/access-denied.html"));
    }

    @ParameterizedTest
    @CsvSource({
            "anonymous, 401",
            "EMPLOYEE, 403",
            "MANAGER, 403",
            "HR, 200"
    })
    void getTeams_accessDependsOnRole(String role, int expectedStatus)
            throws Exception {

        when(teamService.list())
                .thenReturn(List.of(new TeamDto(1L, "Development", 2)));

        MockHttpServletRequestBuilder request = get("/api/hr/teams");

        if (!role.equals("anonymous")) {
            request = request.with(user("test").roles(role));
        }

        mockMvc.perform(request)
                .andExpect(status().is(expectedStatus));
    }

    @ParameterizedTest
    @CsvSource({
            "anonymous, 401",
            "EMPLOYEE, 403",
            "MANAGER, 403",
            "HR, 201"
    })
    void postTeams_accessDependsOnRole(String role, int expectedStatus)
            throws Exception {

        when(teamService.create(any(TeamRequest.class)))
                .thenReturn(new TeamDto(1L, "Development", 2));

        MockHttpServletRequestBuilder request = post("/api/hr/teams")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Development","minStaff":2}
                        """)
                .with(csrf());

        if (!role.equals("anonymous")) {
            request = request.with(user("test").roles(role));
        }

        mockMvc.perform(request)
                .andExpect(status().is(expectedStatus));
    }

    @Test
    @WithMockUser(roles = "HR")
    void postTeams_withoutCsrf_isForbidden() throws Exception {

        mockMvc.perform(post("/api/hr/teams")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Development","minStaff":2}
                                """))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @CsvSource({
            "anonymous, 401",
            "EMPLOYEE, 403",
            "MANAGER, 200",
            "HR, 200"
    })
    void getManagerEndpoint_accessDependsOnRole(
            String role, int expectedStatus) throws Exception {

        MockHttpServletRequestBuilder request =
                get("/api/manager/anything");

        if (!role.equals("anonymous")) {
            request = request.with(user("test").roles(role));
        }

        mockMvc.perform(request)
                .andExpect(status().is(expectedStatus));
    }

    @ParameterizedTest
    @CsvSource({
            "anonymous, 401",
            "EMPLOYEE, 403",
            "MANAGER, 403",
            "HR, 200"
    })
    void getUsers_accessDependsOnRole(String role, int expectedStatus)
            throws Exception {

        when(userService.list(null))
                .thenReturn(List.of(
                        new UserDto(
                                1L,
                                "employee@example.com",
                                "Test Employee",
                                Role.EMPLOYEE,
                                1L,
                                LocalDate.of(2024, 1, 15),
                                BigDecimal.ZERO,
                                true,
                                2
                        )
                ));

        MockHttpServletRequestBuilder request = get("/api/hr/users");

        if (!role.equals("anonymous")) {
            request = request.with(user("test").roles(role));
        }

        mockMvc.perform(request)
                .andExpect(status().is(expectedStatus));
    }

    @ParameterizedTest
    @CsvSource({
            "anonymous, 401",
            "EMPLOYEE, 403",
            "MANAGER, 403",
            "HR, 201"
    })
    void postUsers_accessDependsOnRole(String role, int expectedStatus)
            throws Exception {

        when(userService.create(any(UserCreateRequest.class)))
                .thenReturn(
                        new UserDto(
                                2L,
                                "newuser@example.com",
                                "New User",
                                Role.HR,
                                null,
                                LocalDate.of(2024, 1, 15),
                                BigDecimal.ZERO,
                                true,
                                2
                        )
                );

        MockHttpServletRequestBuilder request = post("/api/hr/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "email": "newuser@example.com",
                            "fullName": "New User",
                            "password": "SecurePass123",
                            "role": "HR",
                            "teamId": null,
                            "hireDate": "2024-01-15",
                            "paidLeaveBalance": 10.0
                        }
                        """)
                .with(csrf());

        if (!role.equals("anonymous")) {
            request = request.with(user("test").roles(role));
        }

        mockMvc.perform(request)
                .andExpect(status().is(expectedStatus));
    }

    @ParameterizedTest
    @CsvSource({
            "anonymous, 401",
            "EMPLOYEE, 403",
            "MANAGER, 403",
            "HR, 200"
    })
    void patchUserActive_accessDependsOnRole(String role, int expectedStatus)
            throws Exception {

        MockHttpServletRequestBuilder request = patch("/api/hr/users/1/active")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"active": false}
                        """)
                .with(csrf());

        if (!role.equals("anonymous")) {
            request = request.with(user("test").roles(role));
        }

        mockMvc.perform(request)
                .andExpect(status().is(expectedStatus));
    }

    @Test
    @WithMockUser(roles = "HR")
    void patchUserActive_withoutCsrf_isForbidden() throws Exception {

        mockMvc.perform(patch("/api/hr/users/1/active")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"active": false}
                                """))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @CsvSource({
            "anonymous, 401",
            "EMPLOYEE, 200",
            "MANAGER, 200",
            "HR, 200"
    })
    void getAllHolidays_requiresAuthentication(
            String role, int expectedStatus) throws Exception {

        when(holidayService.getAllHolidays())
                .thenReturn(List.of(
                        new HolidayDto(
                                LocalDate.of(2026, 12, 25),
                                "Christmas"
                        )
                ));

        MockHttpServletRequestBuilder request = get("/api/AllHolidays");

        if (!role.equals("anonymous")) {
            request = request.with(user("test").roles(role));
        }

        mockMvc.perform(request)
                .andExpect(status().is(expectedStatus));
    }

    @ParameterizedTest
    @CsvSource({
            "anonymous, 401",
            "EMPLOYEE, 200",
            "MANAGER, 200",
            "HR, 200"
    })
    void getHolidaysByYear_requiresAuthentication(
            String role, int expectedStatus) throws Exception {

        when(holidayService.getHolidaysByYear(2026))
                .thenReturn(List.of(
                        new HolidayDto(
                                LocalDate.of(2026, 12, 25),
                                "Christmas"
                        )
                ));

        MockHttpServletRequestBuilder request =
                get("/api/holidays").param("year", "2026");

        if (!role.equals("anonymous")) {
            request = request.with(user("test").roles(role));
        }

        mockMvc.perform(request)
                .andExpect(status().is(expectedStatus));
    }

    @ParameterizedTest
    @CsvSource({
            "anonymous, 401",
            "EMPLOYEE, 403",
            "MANAGER, 403",
            "HR, 201"
    })
    void postHoliday_accessDependsOnRole(
            String role, int expectedStatus) throws Exception {

        when(holidayService.addHoliday(any(HolidayRequest.class)))
                .thenReturn(
                        new HolidayDto(
                                LocalDate.of(2026, 12, 25),
                                "Christmas"
                        )
                );

        MockHttpServletRequestBuilder request = post("/api/hr/holidays")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "date": "2026-12-25",
                            "label": "Christmas"
                        }
                        """)
                .with(csrf());

        if (!role.equals("anonymous")) {
            request = request.with(user("test").roles(role));
        }

        mockMvc.perform(request)
                .andExpect(status().is(expectedStatus));
    }

    @ParameterizedTest
    @CsvSource({
            "anonymous, 401",
            "EMPLOYEE, 403",
            "MANAGER, 403",
            "HR, 200"
    })
    void updateHoliday_accessDependsOnRole(
            String role, int expectedStatus) throws Exception {

        when(holidayService.updateHoliday(
                any(LocalDate.class),
                any(HolidayRequest.class)))
                .thenReturn(
                        new HolidayDto(
                                LocalDate.of(2026, 12, 25),
                                "Updated Holiday"
                        )
                );

        MockHttpServletRequestBuilder request =
                put("/api/hr/holidays/2026-12-25")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "date": "2026-12-25",
                                    "label": "Updated Holiday"
                                }
                                """)
                        .with(csrf());

        if (!role.equals("anonymous")) {
            request = request.with(user("test").roles(role));
        }

        mockMvc.perform(request)
                .andExpect(status().is(expectedStatus));
    }

    @ParameterizedTest
    @CsvSource({
            "anonymous, 401",
            "EMPLOYEE, 403",
            "MANAGER, 403",
            "HR, 204"
    })
    void deleteHoliday_accessDependsOnRole(
            String role, int expectedStatus) throws Exception {

        MockHttpServletRequestBuilder request =
                delete("/api/hr/holidays/2026-12-25")
                        .with(csrf());

        if (!role.equals("anonymous")) {
            request = request.with(user("test").roles(role));
        }

        mockMvc.perform(request)
                .andExpect(status().is(expectedStatus));
    }

    @ParameterizedTest
    @CsvSource({
            "EMPLOYEE, allowed",
            "MANAGER, allowed",
            "HR, denied"
    })
    void employeeNewRequestPageAccessByRole(String role, String access) throws Exception {
        var result = mockMvc.perform(get("/employee/new-request.html").with(user("test").roles(role)));
        if ("denied".equals(access)) {
            result.andExpect(status().isForbidden())
                    .andExpect(forwardedUrl("/access-denied.html"));
        } else {
            result.andExpect(status().is(org.hamcrest.Matchers.not(403)));
            result.andExpect(status().is(org.hamcrest.Matchers.anyOf(
                    org.hamcrest.Matchers.is(200), org.hamcrest.Matchers.is(404))));
        }
    }

    @RestController
    static class ManagerTestController {

        @GetMapping("/api/manager/anything")
        public String managerEndpoint() {
            return "Manager endpoint accessible";
        }
    }
}
