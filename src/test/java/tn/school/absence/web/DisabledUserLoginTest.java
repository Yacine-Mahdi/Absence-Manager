package tn.school.absence.web;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.when;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import tn.school.absence.config.SecurityConfig;
import tn.school.absence.entity.AppUser;
import tn.school.absence.entity.Role;
import tn.school.absence.repository.UserRepository;
import tn.school.absence.security.AppUserDetailsService;
import tn.school.absence.web.controller.AuthController;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, AppUserDetailsService.class})
class DisabledUserLoginTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserDetailsService userDetailsService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void loadUserByUsernameReturnsDisabledDetailsForInactiveUser() {
        when(userRepository.findByEmail("inactive@example.com"))
                .thenReturn(Optional.of(inactiveUser()));

        assertFalse(userDetailsService.loadUserByUsername("inactive@example.com").isEnabled());
    }

    @Test
    void deactivatedUserCannotLogIn() throws Exception {
        when(userRepository.findByEmail("inactive@example.com"))
                .thenReturn(Optional.of(inactiveUser()));

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "inactive@example.com")
                        .param("password", "Password123"))
                .andExpect(status().isUnauthorized());
    }

    private AppUser inactiveUser() {
        AppUser user = new AppUser();
        user.setEmail("inactive@example.com");
        user.setPasswordHash(new BCryptPasswordEncoder().encode("Password123"));
        user.setRole(Role.EMPLOYEE);
        user.setActive(false);
        return user;
    }
}
