package tn.school.absence.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * One injectable Clock. Never call LocalDate.now() in business logic:
 * ask for a Clock so tests can fix "today" (notice-period scenarios need it).
 */
@Configuration
public class ClockConfig {
    @Bean
    Clock clock() {
        return Clock.system(ZoneId.of("Africa/Tunis"));
    }
}
