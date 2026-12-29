package tn.school.absence.web.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.school.absence.repository.UserRepository;
import tn.school.absence.web.dto.MeDto;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository users;

    public AuthController(UserRepository users) {
        this.users = users;
    }

    /** Public. Calling it makes the server set the XSRF-TOKEN cookie (needed before the first POST /login). */
    @GetMapping("/csrf") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void csrf(CsrfToken token) {
        token.getToken();
    }

    /** Who is logged in? The frontend uses this to build the menu. The server still enforces every role. */
    @GetMapping("/me")
    public MeDto me(Authentication auth) {
        var u = users.findByEmail(auth.getName()).orElseThrow();
        return new MeDto(u.getId(), u.getEmail(), u.getFullName(), u.getRole().name(), u.getTeamId(), u.getPaidLeaveBalance());
    }
}
