package tn.school.absence.web.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.school.absence.repository.UserRepository;
import tn.school.absence.service.NotificationInboxService;
import tn.school.absence.web.dto.NotificationDto;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationInboxService inbox;
    private final UserRepository users;

    public NotificationController(NotificationInboxService inbox, UserRepository users) {
        this.inbox = inbox;
        this.users = users;
    }

    @GetMapping
    public List<NotificationDto> list(@RequestParam(defaultValue = "false") boolean unreadOnly,
                                      Authentication auth) {
        return inbox.list(currentUserId(auth), unreadOnly);
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@PathVariable Long id, Authentication auth) {
        inbox.markRead(currentUserId(auth), id);
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllRead(Authentication auth) {
        inbox.markAllRead(currentUserId(auth));
    }

    private Long currentUserId(Authentication auth) {
        return users.findByEmail(auth.getName()).orElseThrow().getId();
    }
}
