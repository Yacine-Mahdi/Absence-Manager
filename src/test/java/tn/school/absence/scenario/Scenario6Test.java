package tn.school.absence.scenario;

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
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tn.school.absence.entity.AppUser;
import tn.school.absence.support.IntegrationTest;
import tn.school.absence.support.TestClock;
import tn.school.absence.support.TestData;

// Scenario 6: July 2027 statistics after the approved absences of scenarios 2 to 4.
@IntegrationTest
@AutoConfigureMockMvc
class Scenario6Test {

    @Autowired MockMvc mvc;
    @Autowired TestData data;
    @Autowired TestClock clock;

    private TestData.SupportTeam team;

    @BeforeEach
    void setUp() {
        clock.setTo(LocalDate.of(2027, 7, 1));
        team = data.seedSupportTeam();
        approve(submit(team.karim(), "PAID", "2027-07-26", "2027-07-30", null));
        approve(submit(team.sonia(), "PAID", "2027-07-28", "2027-08-02", null));
        approve(submit(team.paul(), "SICK", "2027-07-05", "2027-07-07", "CERT-PAUL-0705"));
        approve(submit(team.lea(), "PAID", "2027-08-09", "2027-08-13", null));
    }

    @Test
    void julyShowsEightPaidAndThreeSickDaysForATenPercentAbsenceRate() throws Exception {
        mvc.perform(get("/api/manager/stats").param("month", "2027-07").with(as(team.nadia())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teamSize").value(5))
                .andExpect(jsonPath("$.workingDays").value(22))
                .andExpect(jsonPath("$.absentDays").value(11))
                .andExpect(jsonPath("$.absenceRate").value(10.0))
                .andExpect(jsonPath("$.byType[?(@.typeCode == 'PAID')].days").value(8))
                .andExpect(jsonPath("$.byType[?(@.typeCode == 'SICK')].days").value(3))
                .andExpect(jsonPath("$.employees[?(@.fullName == 'Karim')].paidDays").value(5))
                .andExpect(jsonPath("$.employees[?(@.fullName == 'Sonia')].paidDays").value(3))
                .andExpect(jsonPath("$.employees[?(@.fullName == 'Karim')].paidLeaveBalance").value(15))
                .andExpect(jsonPath("$.employees[?(@.fullName == 'Léa')].paidLeaveBalance").value(6));
    }

    @Test
    void hrChoosesTheTeamAndAManagerCannotReadAnotherTeam() throws Exception {
        mvc.perform(get("/api/manager/stats").param("month", "2027-07")
                        .param("teamId", team.team().getId().toString()).with(as(team.omar())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.absentDays").value(11));
        mvc.perform(get("/api/manager/stats").param("month", "2027-07")
                        .param("teamId", String.valueOf(team.team().getId() + 1)).with(as(team.nadia())))
                .andExpect(status().isNotFound());
    }

    private Long submit(AppUser requester, String type, String start, String end, String ref) {
        String body = """
                {"typeCode":"%s","startDate":"%s","endDate":"%s","justificationProvided":%s,"justificationRef":%s}
                """.formatted(type, start, end, ref != null, ref == null ? "null" : "\"" + ref + "\"");
        try {
            String json = mvc.perform(post("/api/requests").with(as(requester)).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
            return ((Number) JsonPath.read(json, "$.id")).longValue();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private void approve(Long requestId) {
        try {
            // Sonia's leave breaks the minimum on 28-30 Jul: Nadia confirms, as in Scenario 3.
            mvc.perform(post("/api/manager/requests/{id}/approve", requestId).with(as(team.nadia())).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON).content("{\"coverageConfirmed\": true}"))
                    .andExpect(status().isOk());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static RequestPostProcessor as(AppUser person) {
        return user(person.getEmail()).roles(person.getRole().name());
    }
}
