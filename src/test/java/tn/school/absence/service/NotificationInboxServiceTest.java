package tn.school.absence.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tn.school.absence.support.IntegrationTest;
import tn.school.absence.support.TestData;
import tn.school.absence.web.dto.LeaveRequestCreate;
import tn.school.absence.web.dto.NotificationDto;

@IntegrationTest
class NotificationInboxServiceTest {

    @Autowired LeaveRequestService submissions;
    @Autowired NotificationInboxService inbox;
    @Autowired TestData data;

    @Test
    void eachUserSeesOnlyTheirOwnNotifications() {
        var team = data.seedSupportTeam();
        submit(team.lea().getId(), 8, 9, 13);

        assertEquals(1, inbox.list(team.nadia().getId(), false).size());
        assertEquals(0, inbox.list(team.lea().getId(), false).size());
        assertEquals(0, inbox.list(team.karim().getId(), false).size());
    }

    @Test
    void markingAnotherUsersNotificationAnswers404() {
        var team = data.seedSupportTeam();
        submit(team.lea().getId(), 8, 9, 13);
        Long nadiasNotification = inbox.list(team.nadia().getId(), false).get(0).id();

        var error = assertThrows(ResponseStatusException.class,
                () -> inbox.markRead(team.karim().getId(), nadiasNotification));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        assertThrows(ResponseStatusException.class, () -> inbox.markRead(team.karim().getId(), -1L));
        assertEquals(1, inbox.list(team.nadia().getId(), true).size());
    }

    @Test
    void readNotificationsLeaveTheUnreadList() {
        var team = data.seedSupportTeam();
        submit(team.lea().getId(), 8, 9, 13);
        submit(team.sonia().getId(), 9, 6, 7);
        submit(team.karim().getId(), 10, 4, 5);
        Long first = inbox.list(team.nadia().getId(), false).get(0).id();

        inbox.markRead(team.nadia().getId(), first);
        inbox.markRead(team.nadia().getId(), first);

        assertEquals(2, inbox.list(team.nadia().getId(), true).size());
        NotificationDto read = inbox.list(team.nadia().getId(), false).stream()
                .filter(n -> n.id().equals(first)).findFirst().orElseThrow();
        assertNotNull(read.readAt());

        inbox.markAllRead(team.nadia().getId());
        assertEquals(0, inbox.list(team.nadia().getId(), true).size());
        assertEquals(3, inbox.list(team.nadia().getId(), false).size());
    }

    private void submit(Long userId, int month, int startDay, int endDay) {
        submissions.submit(userId, new LeaveRequestCreate("PAID",
                LocalDate.of(2027, month, startDay), LocalDate.of(2027, month, endDay), false, null));
    }
}
