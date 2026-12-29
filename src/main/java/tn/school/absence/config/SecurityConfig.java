package tn.school.absence.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

/**
 * Session-cookie login + CSRF. You must be able to explain this file:
 * 1. which URLs are public,
 * 2. which roles can reach /api/hr/** and /api/manager/**,
 * 3. why the browser must send the X-XSRF-TOKEN header on POST/PUT/DELETE.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain chain(HttpSecurity http) throws Exception {
        http
            .csrf(c -> c
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
            .authorizeHttpRequests(a -> a
                // static files built by Vite (the pages themselves load data through /api)
                .requestMatchers("/", "/index.html", "/login.html", "/access-denied.html", "/assets/**", "/favicon.ico").permitAll()
                .requestMatchers("/api/auth/csrf").permitAll()
                .requestMatchers("/api/hr/**").hasRole("HR")
                .requestMatchers("/api/manager/**").hasAnyRole("MANAGER", "HR")
                .requestMatchers("/hr/**").hasRole("HR")
                .requestMatchers("/manager/**").hasAnyRole("MANAGER", "HR")
                .requestMatchers("/employee/**").hasAnyRole("EMPLOYEE", "MANAGER")
                .requestMatchers("/api/requests/mine").hasAnyRole("EMPLOYEE", "MANAGER")
                .requestMatchers("/api/leave-types", "/api/requests/**", "/api/team/absences", "/api/holidays").authenticated()
                .anyRequest().authenticated())
            // The login page is static HTML. The JS posts to /login and reads the status code.
            .formLogin(f -> f
                .loginPage("/login.html")
                .loginProcessingUrl("/login")
                .successHandler((req, res, auth) -> res.setStatus(HttpStatus.OK.value()))
                .failureHandler((req, res, ex) -> res.setStatus(HttpStatus.UNAUTHORIZED.value()))
                .permitAll())
            .logout(l -> l
                .logoutUrl("/logout")
                .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
            // API calls get 401 (JSON clients), not a redirect to the login page.
            .exceptionHandling(e -> e

                // Unauthenticated API requests: 401
                .defaultAuthenticationEntryPointFor(
                    new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                    new AntPathRequestMatcher("/api/**")
                )

                .accessDeniedHandler((req, res, ex) -> {
                    res.setStatus(HttpStatus.FORBIDDEN.value());
                    if (req.getRequestURI().startsWith("/api/")) {
                        res.setContentType("application/json");
                        res.setCharacterEncoding("UTF-8");
                        res.getWriter().write("{\"rule\":null,\"message\":\"Access denied\"}");
                    } else {
                        req.getRequestDispatcher("/access-denied.html").forward(req, res);
                    }
                }));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
