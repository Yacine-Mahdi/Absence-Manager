package tn.school.absence.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tn.school.absence.domain.rule.RuleCode;
import tn.school.absence.entity.AppUser;
import tn.school.absence.support.IntegrationTest;
import tn.school.absence.support.TestData;
import tn.school.absence.web.dto.ApproveRequest;
import tn.school.absence.web.dto.LeaveRequestCreate;

@IntegrationTest
@AutoConfigureMockMvc
class Scenario3Test {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private TestData data;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbc;

    private TestData.SupportTeam support;

    @BeforeEach
    void seedSupportTeam() {
        support = data.seedSupportTeam();
    }

    @Test
    void paulIsRefusedWithFiveDaysAvailableAndNineRequested() throws Exception {
        ResultActions refused = submitPaid(support.paul(), date(8, 9), date(8, 20))
                .andExpect(jsonPath("$.message", matchesPattern(".*\\b5\\b.*\\b9\\b.*")));

        assertRefused(refused, RuleCode.INSUFFICIENT_BALANCE);
    }

    @Test
    void leaIsRefusedWhenHerNewRequestOverlapsHerPendingRequest() throws Exception {
        submitPaid(support.lea(), date(8, 9), date(8, 13))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));

        assertRefused(submitPaid(support.lea(), date(8, 12), date(8, 16)), RuleCode.OVERLAP);
    }

    @Test
    void nadiaSeesThreeShortfallsAndMustConfirmSoniasApproval() throws Exception {
        long karimRequest = submit(support.karim(), date(7, 26), date(7, 30), 5);
        approve(karimRequest, false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        long soniaRequest = submit(support.sonia(), date(7, 28), date(8, 2), 4);
        ResultActions inbox = mvc.perform(get("/api/manager/requests")
                        .param("status", "PENDING")
                        .with(asUser(support.nadia())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].request.id").value(is(soniaRequest), Long.class));
        assertCoverageDays(inbox, "$[0].coverageAlerts");

        ResultActions unconfirmed = approve(soniaRequest, false)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.rule").value(RuleCode.MIN_COVERAGE.name()));
        assertCoverageDays(unconfirmed, "$.days");
        entityManager.flush();
        assertThat(jdbc.queryForObject(
                "SELECT status FROM leave_requests WHERE id = ?", String.class, soniaRequest))
                .isEqualTo("PENDING");
        assertSoniaBalance("12");

        approve(soniaRequest, true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.workingDays").value(4));
        entityManager.flush();
        assertSoniaBalance("8");
        assertThat(jdbc.queryForObject(
                "SELECT coverage_override_by FROM leave_requests WHERE id = ?", Long.class, soniaRequest))
                .isEqualTo(support.nadia().getId());
    }

    private ResultActions submitPaid(AppUser requester, LocalDate start, LocalDate end) throws Exception {
        var body = new LeaveRequestCreate("PAID", start, end, false, null);
        return mvc.perform(post("/api/requests")
                .with(asUser(requester))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(body)));
    }

    private long submit(AppUser requester, LocalDate start, LocalDate end, int workingDays) throws Exception {
        var response = submitPaid(requester, start, end)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.workingDays").value(workingDays))
                .andReturn().getResponse();
        return json.readTree(response.getContentAsByteArray()).required("id").longValue();
    }

    private ResultActions approve(long requestId, boolean coverageConfirmed) throws Exception {
        return mvc.perform(post("/api/manager/requests/{id}/approve", requestId)
                .with(asUser(support.nadia()))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(new ApproveRequest(coverageConfirmed))));
    }

    private void assertRefused(ResultActions refused, RuleCode rule) throws Exception {
        var response = refused.andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.rule").value(rule.name()))
                .andReturn().getResponse();
        long requestId = json.readTree(response.getContentAsByteArray()).required("requestId").longValue();

        // Flush JPA writes before reading the stored outcome through JDBC.
        entityManager.flush();
        assertThat(jdbc.queryForObject(
                "SELECT status FROM leave_requests WHERE id = ?", String.class, requestId))
                .isEqualTo("REJECTED");
        assertThat(jdbc.queryForObject(
                "SELECT rejection_rule FROM leave_requests WHERE id = ?", String.class, requestId))
                .isEqualTo(rule.name());
        assertThat(jdbc.queryForList(
                "SELECT rule_code FROM conflict_log WHERE request_id = ?", String.class, requestId))
                .containsExactly(rule.name());
    }

    private static void assertCoverageDays(ResultActions response, String path) throws Exception {
        List<String> expectedDates = List.of("2027-07-28", "2027-07-29", "2027-07-30");
        response.andExpect(jsonPath(path + ".length()").value(expectedDates.size()));
        for (int i = 0; i < expectedDates.size(); i++) {
            String day = path + "[" + i + "]";
            response.andExpect(jsonPath(day + ".date").value(expectedDates.get(i)))
                    .andExpect(jsonPath(day + ".present").value(3))
                    .andExpect(jsonPath(day + ".required").value(4));
        }
    }

    private void assertSoniaBalance(String expected) {
        assertThat(jdbc.queryForObject("SELECT paid_leave_balance FROM users WHERE id = ?",
                BigDecimal.class, support.sonia().getId()))
                .isEqualByComparingTo(expected);
    }

    private static RequestPostProcessor asUser(AppUser appUser) {
        return user(appUser.getEmail()).roles(appUser.getRole().name());
    }

    private static LocalDate date(int month, int day) {
        return LocalDate.of(2027, month, day);
    }
}
