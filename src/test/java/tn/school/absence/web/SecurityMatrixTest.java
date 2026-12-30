package tn.school.absence.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import tn.school.absence.config.SecurityConfig;
import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.Role;
import tn.school.absence.repository.UserRepository;
import tn.school.absence.service.DecisionResult;
import tn.school.absence.service.LeaveRequestCancelService;
import tn.school.absence.service.LeaveRequestReadService;
import tn.school.absence.service.LeaveRequestService;
import tn.school.absence.service.NotificationInboxService;
import tn.school.absence.service.OptimizationService;
import tn.school.absence.service.StatsService;
import tn.school.absence.service.RequestDecisionService;
import tn.school.absence.service.SubmitResult;
import tn.school.absence.service.UserService;
import tn.school.absence.web.controller.LeaveRequestCancelController;
import tn.school.absence.web.controller.LeaveRequestController;
import tn.school.absence.web.controller.LeaveRequestReadController;
import tn.school.absence.web.controller.ManagerRequestController;
import tn.school.absence.web.controller.NotificationController;
import tn.school.absence.web.controller.OptimizationController;
import tn.school.absence.web.controller.StatsController;
import tn.school.absence.web.controller.UserController;

@WebMvcTest({
        LeaveRequestReadController.class,
        LeaveRequestController.class,
        LeaveRequestCancelController.class,
        ManagerRequestController.class,
        UserController.class,
        NotificationController.class,
        OptimizationController.class,
        StatsController.class
})
@Import(SecurityConfig.class)
class SecurityMatrixTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LeaveRequestReadService readService;

    @MockitoBean
    private LeaveRequestService submitService;

    @MockitoBean
    private LeaveRequestCancelService cancelService;

    @MockitoBean
    private RequestDecisionService decisionService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private NotificationInboxService notificationInbox;

    @MockitoBean
    private OptimizationService optimizationService;

    @MockitoBean
    private StatsService statsService;

    @MockitoBean
    private UserRepository users;

    @BeforeEach
    void stubs() {
        AppUser viewer = new AppUser();
        viewer.setEmail("test");
        viewer.setRole(Role.EMPLOYEE);
        when(users.findByEmail(any())).thenReturn(Optional.of(viewer));
        when(readService.leaveTypes()).thenReturn(List.of());
        when(readService.myRequests(any(), any())).thenReturn(List.of());
        when(readService.get(any(), any())).thenReturn(null);
        when(readService.inbox(any(), any())).thenReturn(List.of());
        when(readService.teamAbsences(any(), any(), any(), any())).thenReturn(List.of());
        when(submitService.submit(any(), any())).thenReturn(new SubmitResult(null, null));
        when(cancelService.cancel(any(), any())).thenReturn(null);
        when(decisionService.approve(any(), any(), anyBoolean()))
                .thenReturn(new DecisionResult(HttpStatus.OK, null));
        when(decisionService.reject(any(), any(), any()))
                .thenReturn(new DecisionResult(HttpStatus.OK, null));
    }

    static Stream<Arguments> roleMatrix() {
        return Stream.of(
                Arguments.of("GET", "/api/leave-types", 401, 200, 200, 200),
                Arguments.of("GET", "/api/requests/mine?status=PENDING", 401, 200, 200, 403),
                Arguments.of("GET", "/api/requests/1", 401, 200, 200, 200),
                Arguments.of("GET", "/api/manager/requests?status=PENDING", 401, 403, 200, 200),
                Arguments.of("GET", "/api/team/absences?from=2027-07-01&to=2027-07-10", 401, 200, 200, 200),
                Arguments.of("GET", "/api/notifications?unreadOnly=true", 401, 200, 200, 200),
                Arguments.of("POST", "/api/requests", 401, 201, 201, 201),
                Arguments.of("POST", "/api/requests/1/cancel", 401, 200, 200, 200),
                Arguments.of("POST", "/api/manager/requests/1/approve", 401, 403, 200, 200),
                Arguments.of("POST", "/api/manager/requests/1/reject", 401, 403, 200, 200),
                Arguments.of("POST", "/api/notifications/1/read", 401, 204, 204, 204),
                Arguments.of("POST", "/api/notifications/read-all", 401, 204, 204, 204),
                Arguments.of("POST", "/api/manager/optimization", 401, 403, 200, 200),
                Arguments.of("POST", "/api/manager/optimization/1/apply", 401, 403, 200, 200),
                Arguments.of("GET", "/api/manager/stats?month=2027-07", 401, 403, 200, 200),
                Arguments.of("PATCH", "/api/hr/users/1/active", 401, 403, 403, 200)
        );
    }

    @ParameterizedTest(name = "{0} {1}: anon={2}, E={3}, M={4}, HR={5}")
    @MethodSource("roleMatrix")
    void urlAccessMatchesRoleMatrix(
            String method,
            String url,
            int anonymous,
            int employee,
            int manager,
            int hr
    ) throws Exception {
        assertStatus(method, url, null, anonymous);
        assertStatus(method, url, "EMPLOYEE", employee);
        assertStatus(method, url, "MANAGER", manager);
        assertStatus(method, url, "HR", hr);
    }

    static Stream<Arguments> csrfCases() {
        return Stream.of(
                Arguments.of("/api/requests", "EMPLOYEE", 201),
                Arguments.of("/api/requests/1/cancel", "HR", 200),
                Arguments.of("/api/manager/requests/1/approve", "MANAGER", 200),
                Arguments.of("/api/manager/requests/1/reject", "MANAGER", 200),
                Arguments.of("/api/notifications/1/read", "EMPLOYEE", 204),
                Arguments.of("/api/notifications/read-all", "EMPLOYEE", 204)
        );
    }

    @ParameterizedTest(name = "POST {0} without CSRF -> 403, with CSRF -> {2}")
    @MethodSource("csrfCases")
    void postWithoutCsrfIsForbidden(String url, String role, int withCsrf) throws Exception {
        mockMvc.perform(post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyFor(url))
                        .with(user("test").roles(role)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyFor(url))
                        .with(user("test").roles(role))
                        .with(csrf()))
                .andExpect(status().is(withCsrf));
    }

    private void assertStatus(String method, String url, String role, int expected) throws Exception {
        MockHttpServletRequestBuilder request = switch (method) {
            case "GET" -> get(url);
            case "POST" -> post(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(bodyFor(url))
                    .with(csrf());
            case "PATCH" -> patch(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"active\": false}")
                    .with(csrf());
            default -> throw new IllegalArgumentException(method);
        };
        if (role != null) {
            request = request.with(user("test").roles(role));
        }
        mockMvc.perform(request).andExpect(status().is(expected));
    }

    private static String bodyFor(String url) {
        if (url.equals("/api/requests")) {
            return """
                    {"typeCode":"PAID","startDate":"2027-08-09","endDate":"2027-08-13",
                     "justificationProvided":false,"justificationRef":null}
                    """;
        }
        if (url.endsWith("/approve")) {
            return "{\"coverageConfirmed\": false}";
        }
        if (url.equals("/api/manager/optimization")) {
            return "{\"windowStart\":\"2027-08-16\",\"windowEnd\":\"2027-08-20\"}";
        }
        if (url.endsWith("/reject")) {
            return "{\"comment\": \"Period chargee\"}";
        }
        return "{}";
    }
}
