package tn.school.absence.scenario;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tn.school.absence.entity.AppUser;
import tn.school.absence.support.IntegrationTest;
import tn.school.absence.support.TestClock;
import tn.school.absence.support.TestData;

// Scenario 4 of docs/scenarios.md, through the HTTP API with each real user.
@IntegrationTest
@AutoConfigureMockMvc
class Scenario4Test {

    @Autowired MockMvc mvc;
    @Autowired TestData data;
    @Autowired TestClock clock;

    private TestData.SupportTeam team;

    @BeforeEach
    void setUp() {
        // Tue 6 Jul 2027: Fri 9 Jul is 3 days away, Mon 5 Jul has already started.
        clock.setTo(LocalDate.of(2027, 7, 6));
        team = data.seedSupportTeam();
    }

    @Test
    void paidLeaveStartingInThreeDaysIsRefusedForNotice() throws Exception {
        submit(team.lea(), "PAID", "2027-07-09", "2027-07-09", false, null)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.rule").value("NOTICE_PERIOD"));
    }

    @Test
    void sickLeaveNeedsProofButNoNoticeAndKeepsTheBalance() throws Exception {
        submit(team.paul(), "SICK", "2027-07-05", "2027-07-07", false, null)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.rule").value("MISSING_JUSTIFICATION"));

        Long id = createdId(submit(team.paul(), "SICK", "2027-07-05", "2027-07-07", true, "CERT-PAUL-0705"));
        approve(team.nadia(), id).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        balanceIs(team.paul(), 5);
    }

    @Test
    void aManagerCannotApproveHerOwnRequestButHrCan() throws Exception {
        Long id = createdId(submit(team.nadia(), "PAID", "2027-09-20", "2027-09-20", false, null));

        approve(team.nadia(), id)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.rule").value("SELF_APPROVAL"));
        approve(team.omar(), id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void birthAndBereavementNeedProofAndNeverTouchTheBalance() throws Exception {
        submit(team.karim(), "BIRTH", "2027-09-06", "2027-09-06", false, null)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.rule").value("MISSING_JUSTIFICATION"));
        submit(team.lea(), "BEREAVEMENT", "2027-09-07", "2027-09-07", false, null)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.rule").value("MISSING_JUSTIFICATION"));

        Long birth = createdId(submit(team.karim(), "BIRTH", "2027-09-06", "2027-09-06", true, "ACTE-NAISS-77"));
        Long bereavement = createdId(submit(team.lea(), "BEREAVEMENT", "2027-09-07", "2027-09-07", true, "ACTE-DECES-12"));
        approve(team.nadia(), birth).andExpect(status().isOk());
        approve(team.nadia(), bereavement).andExpect(status().isOk());

        balanceIs(team.karim(), 20);
        balanceIs(team.lea(), 10);
    }

    @Test
    void sickDetailsAreVisibleOnlyToTheManagerHrAndTheEmployee() throws Exception {
        Long id = createdId(submit(team.paul(), "SICK", "2027-07-05", "2027-07-07", true, "CERT-PAUL-0705"));
        approve(team.nadia(), id).andExpect(status().isOk());

        // Colleague: the calendar shows "ABSENT" and the request itself does not exist for her.
        teamAbsences(team.lea())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[*].typeCode", everyItem(is("ABSENT"))))
                .andExpect(jsonPath("$[0].justificationRef").doesNotExist());
        requestDetail(team.lea(), id).andExpect(status().isNotFound());

        for (AppUser allowed : new AppUser[] {team.nadia(), team.omar(), team.paul()}) {
            teamAbsences(allowed)
                    .andExpect(jsonPath("$[*].typeCode", everyItem(is("SICK"))));
            requestDetail(allowed, id)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.typeCode").value("SICK"))
                    .andExpect(jsonPath("$.justificationRef").value("CERT-PAUL-0705"));
        }
    }

    private ResultActions teamAbsences(AppUser viewer) throws Exception {
        return mvc.perform(get("/api/team/absences").with(as(viewer))
                        .param("from", "2027-07-05").param("to", "2027-07-07")
                        .param("teamId", team.team().getId().toString()))
                .andExpect(status().isOk());
    }

    private ResultActions requestDetail(AppUser viewer, Long requestId) throws Exception {
        return mvc.perform(get("/api/requests/{id}", requestId).with(as(viewer)));
    }

    private ResultActions submit(AppUser requester, String type, String start, String end,
                                 boolean justificationProvided, String justificationRef) throws Exception {
        String ref = justificationRef == null ? "null" : "\"" + justificationRef + "\"";
        String body = """
                {"typeCode":"%s","startDate":"%s","endDate":"%s","justificationProvided":%s,"justificationRef":%s}
                """.formatted(type, start, end, justificationProvided, ref);
        return mvc.perform(post("/api/requests").with(as(requester)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private Long createdId(ResultActions created) throws Exception {
        String json = created.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private ResultActions approve(AppUser approver, Long requestId) throws Exception {
        // Confirmed, so a coverage alert can never hide the rule under test.
        return mvc.perform(post("/api/manager/requests/{id}/approve", requestId).with(as(approver)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"coverageConfirmed\": true}"));
    }

    private void balanceIs(AppUser person, double expected) throws Exception {
        mvc.perform(get("/api/auth/me").with(as(person)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paidLeaveBalance").value(expected));
    }

    private static RequestPostProcessor as(AppUser person) {
        return user(person.getEmail()).roles(person.getRole().name());
    }
}
