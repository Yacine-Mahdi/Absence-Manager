package tn.school.absence.scenario;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tn.school.absence.entity.AbsenceDay;
import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.LeaveRequest;
import tn.school.absence.entity.RequestStatus;
import tn.school.absence.repository.AbsenceDayRepository;
import tn.school.absence.repository.LeaveRequestRepository;
import tn.school.absence.support.IntegrationTest;
import tn.school.absence.support.TestClock;
import tn.school.absence.support.TestData;

// Scenarios 5 and 7: optimization of one week, then re-optimization after a cancellation.
@IntegrationTest
@AutoConfigureMockMvc
class Scenario5Test {

    @Autowired MockMvc mvc;
    @Autowired TestData data;
    @Autowired TestClock clock;
    @Autowired LeaveRequestRepository requests;
    @Autowired AbsenceDayRepository absenceDays;

    private TestData.SupportTeam team;

    @BeforeEach
    void setUp() {
        clock.setTo(LocalDate.of(2027, 7, 5));
        team = data.seedSupportTeam();
        // Approved August 2026 leaves give Karim and Paul rotation = 0 for August 2027.
        approvedLastYear(team.karim(), LocalDate.of(2026, 8, 10));
        approvedLastYear(team.paul(), LocalDate.of(2026, 8, 17));
    }

    @Test
    void scenario5OnlySoniaIsGrantedAndFifoWouldOnlyGrantPaul() throws Exception {
        // Arrival order Paul, Karim, Léa, Sonia, one day apart.
        Long paul = submitOn(6, team.paul(), "2027-08-16", "2027-08-20");
        Long karim = submitOn(7, team.karim(), "2027-08-16", "2027-08-20");
        Long lea = submitOn(8, team.lea(), "2027-08-16", "2027-08-20");
        Long sonia = submitOn(9, team.sonia(), "2027-08-16", "2027-08-20");

        String run = optimize(team.nadia(), "2027-08-16", "2027-08-20")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalValue").value(40))
                .andExpect(jsonPath("$.fifoValue").value(5))
                .andExpect(jsonPath("$.applied").value(false))
                .andExpect(jsonPath("$.items[*].score", contains(8, 7, 6, 1)))
                .andExpect(jsonPath("$.items[*].granted", contains(true, false, false, false)))
                .andExpect(jsonPath("$.items[*].fifoGranted", contains(false, false, false, true)))
                .andReturn().getResponse().getContentAsString();
        Long runId = ((Number) JsonPath.read(run, "$.runId")).longValue();

        apply(team.nadia(), runId).andExpect(status().isOk()).andExpect(jsonPath("$.applied").value(true));

        assertStatus(sonia, "APPROVED");
        for (Long refused : List.of(lea, karim, paul)) {
            assertStatus(refused, "REJECTED");
        }
        assertBalance(team.sonia(), 7);
        assertBalance(team.paul(), 5);
        apply(team.nadia(), runId).andExpect(status().isConflict());
    }

    @Test
    void scenario7LeaCancelsThenTheNewWeekIsReoptimizedAndKarimIsGranted() throws Exception {
        Long lea = submitOn(6, team.lea(), "2027-08-09", "2027-08-13");
        mvc.perform(post("/api/manager/requests/{id}/approve", lea).with(as(team.nadia())).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"coverageConfirmed\": true}"))
                .andExpect(status().isOk());
        assertBalance(team.lea(), 6);

        mvc.perform(post("/api/requests/{id}/cancel", lea).with(as(team.lea())).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        assertBalance(team.lea(), 10);
        mvc.perform(get("/api/team/absences").with(as(team.nadia()))
                        .param("from", "2027-08-09").param("to", "2027-08-13"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/notifications").with(as(team.nadia())))
                .andExpect(jsonPath("$[*].type", hasItem("REQUEST_CANCELLED")));

        Long karim = submitOn(7, team.karim(), "2027-08-23", "2027-08-27");
        String run = optimize(team.nadia(), "2027-08-23", "2027-08-27")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].granted").value(true))
                .andExpect(jsonPath("$.totalValue").value(30))
                .andReturn().getResponse().getContentAsString();
        apply(team.nadia(), ((Number) JsonPath.read(run, "$.runId")).longValue()).andExpect(status().isOk());

        assertStatus(karim, "APPROVED");
        assertBalance(team.karim(), 15);
    }

    @Test
    void hrMustChooseATeam() throws Exception {
        optimize(team.omar(), "2027-08-16", "2027-08-20").andExpect(status().isBadRequest());
    }

    private Long submitOn(int julyDay, AppUser requester, String start, String end) throws Exception {
        clock.setTo(LocalDate.of(2027, 7, julyDay));
        String body = """
                {"typeCode":"PAID","startDate":"%s","endDate":"%s","justificationProvided":false,"justificationRef":null}
                """.formatted(start, end);
        String json = mvc.perform(post("/api/requests").with(as(requester)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private ResultActions optimize(AppUser actor, String windowStart, String windowEnd) throws Exception {
        return mvc.perform(post("/api/manager/optimization").with(as(actor)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"windowStart\":\"%s\",\"windowEnd\":\"%s\"}".formatted(windowStart, windowEnd)));
    }

    private ResultActions apply(AppUser actor, Long runId) throws Exception {
        return mvc.perform(post("/api/manager/optimization/{id}/apply", runId).with(as(actor)).with(csrf()));
    }

    private void assertStatus(Long requestId, String expected) throws Exception {
        mvc.perform(get("/api/requests/{id}", requestId).with(as(team.nadia())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(expected));
    }

    private void assertBalance(AppUser person, double expected) throws Exception {
        mvc.perform(get("/api/auth/me").with(as(person)))
                .andExpect(jsonPath("$.paidLeaveBalance").value(expected));
    }

    private void approvedLastYear(AppUser employee, LocalDate monday) {
        LeaveRequest r = new LeaveRequest();
        r.setUser(employee);
        r.setTypeCode("PAID");
        r.setStartDate(monday);
        r.setEndDate(monday.plusDays(4));
        r.setWorkingDays(5);
        r.setStatus(RequestStatus.APPROVED);
        r.setSubmittedAt(monday.minusMonths(1).atTime(9, 0));
        r.setDecidedBy(team.nadia());
        r.setDecidedAt(monday.minusMonths(1).plusDays(1).atTime(10, 0));
        Long id = requests.save(r).getId();
        for (int i = 0; i < 5; i++) {
            absenceDays.save(new AbsenceDay(new AbsenceDay.Key(id, monday.plusDays(i)),
                    employee.getId(), employee.getTeamId(), "PAID"));
        }
    }

    private static RequestPostProcessor as(AppUser person) {
        return user(person.getEmail()).roles(person.getRole().name());
    }
}
